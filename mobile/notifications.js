import { useEffect, useState } from 'react'
import EventSource from 'react-native-sse'
import * as Notifications from 'expo-notifications'
import { api, SERVER } from './config'

// cum se afișează notificările cât timp aplicația e deschisă
Notifications.setNotificationHandler({
    handleNotification: async () => ({
        shouldShowAlert: true,
        shouldShowBanner: true,
        shouldShowList: true,
        shouldPlaySound: true,
        shouldSetBadge: false,
    }),
})

/** Notificările unui angajat: încărcare, marcare ca citite și primire live (SSE). */
export function useNotifications(user) {
    const [notifications, setNotifications] = useState([])

    async function load() {
        try {
            const response = await api.get(`/notification/employee/${user.id}`)
            setNotifications(response.data)
        } catch (e) {
            // fără conexiune: lista rămâne cum era
        }
    }

    async function markSeen(notification) {
        if (notification.seen) return
        await api.put(`/notification/${notification.id}/seen`)
        setNotifications(list => list.map(n => (n.id === notification.id ? { ...n, seen: true } : n)))
    }

    async function markAllSeen() {
        const unread = notifications.filter(n => !n.seen)
        await Promise.all(unread.map(n => api.put(`/notification/${n.id}/seen`)))
        setNotifications(list => list.map(n => ({ ...n, seen: true })))
    }

    useEffect(() => {
        load()

        // cerem voie să afișăm notificări (iPhone-ul întreabă o singură dată)
        Notifications.requestPermissionsAsync().catch(() => {})

        // conexiunea permanentă cu serverul
        const source = new EventSource(`${SERVER}/notification/stream/${user.id}`)

        source.addEventListener('notification', async event => {
            const notification = JSON.parse(event.data)

            // 1. o punem prima în listă
            setNotifications(list => [notification, ...list])

            // 2. o afișăm ca notificare de iPhone
            try {
                await Notifications.scheduleNotificationAsync({
                    content: { title: 'Ture 🔔', body: notification.message },
                    trigger: null, // null = imediat
                })
            } catch (e) {
                // dacă nu avem voie să afișăm notificări, rămâne doar în listă
            }
        })

        // când se schimbă utilizatorul sau se iese din aplicație: închidem conexiunea
        return () => source.close()
    }, [user.id])

    const unreadCount = notifications.filter(n => !n.seen).length

    return { notifications, unreadCount, load, markSeen, markAllSeen }
}