import { useEffect, useState } from 'react'
import { View, Text, ScrollView, RefreshControl, ActivityIndicator, StyleSheet } from 'react-native'
import { api } from '../config'
import { toIso, addDays, formatLong, shortTime } from '../dates'

export default function ShiftsScreen({ user }) {
    const [shifts, setShifts] = useState([])
    const [loading, setLoading] = useState(true)
    const [refreshing, setRefreshing] = useState(false)
    const [error, setError] = useState('')

    async function load() {
        try {
            const today = new Date()
            const response = await api.get(`/assignment/employee/${user.id}/shifts`, {
                params: { from: toIso(today), to: toIso(addDays(today, 30)) },
            })
            setShifts(response.data)
            setError('')
        } catch (e) {
            setError('Nu am putut încărca turele. Trage în jos ca să încerci din nou.')
        }
    }

    useEffect(() => {
        load().finally(() => setLoading(false))
    }, [])

    // „trage în jos ca să reîncarci”
    async function onRefresh() {
        setRefreshing(true)
        await load()
        setRefreshing(false)
    }

    const totalHours = shifts.reduce((sum, s) => sum + s.hours, 0)

    // grupăm turele pe zile: [{ date: '2026-12-14', shifts: [...] }, ...]
    const days = []
    for (const shift of shifts) {
        const last = days[days.length - 1]
        if (last && last.date === shift.date) {
            last.shifts.push(shift)
        } else {
            days.push({ date: shift.date, shifts: [shift] })
        }
    }

    if (loading) {
        return <ActivityIndicator size="large" style={{ marginTop: 40 }} />
    }

    return (
        <ScrollView
            contentContainerStyle={styles.container}
            refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
        >
            <View style={styles.summary}>
                <Text style={styles.summaryBig}>
                    {shifts.length} {shifts.length === 1 ? 'tură' : 'ture'} · {totalHours} ore
                </Text>
                <Text style={styles.summarySmall}>în următoarele 30 de zile</Text>
            </View>

            {error !== '' && <Text style={styles.error}>{error}</Text>}

            {shifts.length === 0 && error === '' && (
                <Text style={styles.empty}>Nu ai ture publicate în perioada asta. 🌴</Text>
            )}

            {days.map(day => (
                <View key={day.date} style={{ marginBottom: 16 }}>
                    <Text style={styles.dayTitle}>{formatLong(day.date)}</Text>
                    {day.shifts.map(shift => (
                        <View key={shift.id} style={styles.shiftCard}>
                            <View style={{ flex: 1 }}>
                                <Text style={styles.time}>
                                    {shortTime(shift.startTime)} – {shortTime(shift.endTime)}
                                </Text>
                                {shift.label ? <Text style={styles.label}>{shift.label}</Text> : null}
                            </View>
                            <Text style={styles.hours}>{shift.hours}h</Text>
                        </View>
                    ))}
                </View>
            ))}
        </ScrollView>
    )
}

const styles = StyleSheet.create({
    container: { padding: 20 },
    summary: { backgroundColor: '#1976d2', borderRadius: 16, padding: 20, marginBottom: 20 },
    summaryBig: { color: 'white', fontSize: 22, fontWeight: 'bold' },
    summarySmall: { color: 'white', opacity: 0.85, marginTop: 4 },
    error: { color: '#C62828', marginBottom: 12 },
    empty: { color: 'gray', textAlign: 'center', marginTop: 30, fontSize: 16 },
    dayTitle: { fontSize: 15, fontWeight: '600', color: '#555', marginBottom: 6, textTransform: 'capitalize' },
    shiftCard: {
        flexDirection: 'row',
        alignItems: 'center',
        backgroundColor: 'white',
        borderRadius: 12,
        padding: 16,
        marginBottom: 8,
        borderLeftWidth: 5,
        borderLeftColor: '#1976d2',
    },
    time: { fontSize: 18, fontWeight: 'bold' },
    label: { color: 'gray', marginTop: 2 },
    hours: { fontSize: 16, fontWeight: '600', color: '#1976d2' },
})