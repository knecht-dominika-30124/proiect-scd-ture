import { useEffect, useState } from 'react'
import { View, Text, Pressable, ActivityIndicator, StyleSheet } from 'react-native'
import { StatusBar } from 'expo-status-bar'
import { Ionicons } from '@expo/vector-icons'
import AsyncStorage from '@react-native-async-storage/async-storage'
import LoginScreen from './screens/LoginScreen'
import ShiftsScreen from './screens/ShiftsScreen'
import TimeOffScreen from './screens/TimeOffScreen'
import NotificationsScreen from './screens/NotificationsScreen'
import { useNotifications } from './notifications'

const TABS = [
    { key: 'shifts', label: 'Ture', icon: 'calendar' },
    { key: 'timeoff', label: 'Concediu', icon: 'airplane' },
    { key: 'notifications', label: 'Notificări', icon: 'notifications' },
]

// ================= App: login sau aplicația =================

export default function App() {
    const [user, setUser] = useState(null)
    const [ready, setReady] = useState(false)

    useEffect(() => {
        AsyncStorage.getItem('currentUser')
            .then(saved => {
                if (saved) setUser(JSON.parse(saved))
            })
            .finally(() => setReady(true))
    }, [])

    async function login(employee) {
        setUser(employee)
        await AsyncStorage.setItem('currentUser', JSON.stringify(employee))
    }

    async function logout() {
        setUser(null)
        await AsyncStorage.removeItem('currentUser')
    }

    if (!ready) {
        return (
            <View style={styles.center}>
                <ActivityIndicator size="large" />
            </View>
        )
    }

    if (!user) {
        return (
            <>
                <LoginScreen onLogin={login} />
                <StatusBar style="dark" />
            </>
        )
    }

    // key={user.id}: alt utilizator = MainApp nou, cu conexiunea lui
    return <MainApp key={user.id} user={user} onLogout={logout} />
}

// ================= MainApp: aplicația după login =================

function MainApp({ user, onLogout }) {
    const [tab, setTab] = useState('shifts')
    const { notifications, unreadCount, load, markSeen, markAllSeen } = useNotifications(user)

    return (
        <View style={styles.container}>
            <View style={styles.header}>
                <Text style={styles.hello}>Bună, {user.name.split(' ')[0]}! 👋</Text>
                <Pressable onPress={onLogout}>
                    <Text style={styles.logout}>Ieșire</Text>
                </Pressable>
            </View>

            <View style={{ flex: 1 }}>
                {tab === 'shifts' && <ShiftsScreen user={user} />}
                {tab === 'timeoff' && <TimeOffScreen user={user} />}
                {tab === 'notifications' && (
                    <NotificationsScreen
                        notifications={notifications}
                        unreadCount={unreadCount}
                        onMarkSeen={markSeen}
                        onMarkAllSeen={markAllSeen}
                        onRefresh={load}
                    />
                )}
            </View>

            <View style={styles.tabBar}>
                {TABS.map(t => {
                    const active = tab === t.key
                    const badge = t.key === 'notifications' ? unreadCount : 0
                    return (
                        <Pressable key={t.key} style={styles.tab} onPress={() => setTab(t.key)}>
                            <View>
                                <Ionicons
                                    name={active ? t.icon : `${t.icon}-outline`}
                                    size={24}
                                    color={active ? '#1976d2' : 'gray'}
                                />
                                {badge > 0 && (
                                    <View style={styles.badge}>
                                        <Text style={styles.badgeText}>{badge > 9 ? '9+' : badge}</Text>
                                    </View>
                                )}
                            </View>
                            <Text style={[styles.tabLabel, active && styles.tabLabelActive]}>{t.label}</Text>
                        </Pressable>
                    )
                })}
            </View>

            <StatusBar style="dark" />
        </View>
    )
}

const styles = StyleSheet.create({
    center: { flex: 1, justifyContent: 'center', alignItems: 'center' },
    container: { flex: 1, backgroundColor: '#F6F4FA' },
    header: {
        flexDirection: 'row',
        justifyContent: 'space-between',
        alignItems: 'center',
        paddingTop: 60,
        paddingHorizontal: 20,
        paddingBottom: 10,
    },
    hello: { fontSize: 24, fontWeight: 'bold' },
    logout: { color: '#1976d2', fontSize: 16 },
    tabBar: {
        flexDirection: 'row',
        backgroundColor: 'white',
        borderTopWidth: 1,
        borderTopColor: '#e0e0e0',
        paddingBottom: 28,
        paddingTop: 8,
    },
    tab: { flex: 1, alignItems: 'center' },
    tabLabel: { fontSize: 12, color: 'gray', marginTop: 2 },
    tabLabelActive: { color: '#1976d2', fontWeight: '600' },
    badge: {
        position: 'absolute',
        top: -4,
        right: -10,
        backgroundColor: '#C62828',
        borderRadius: 9,
        minWidth: 18,
        height: 18,
        alignItems: 'center',
        justifyContent: 'center',
        paddingHorizontal: 4,
    },
    badgeText: { color: 'white', fontSize: 11, fontWeight: 'bold' },
})