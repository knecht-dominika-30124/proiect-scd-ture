import { useEffect, useState } from 'react'
import {
    View, Text, TextInput, Pressable, ScrollView, RefreshControl,
    ActivityIndicator, Alert, StyleSheet,
} from 'react-native'
import DateTimePicker from '@react-native-community/datetimepicker'
import { api } from '../config'
import { toIso, formatShort, daysBetween } from '../dates'

const STATUS = {
    PENDING: { text: 'În așteptare', color: '#F9A825' },
    APPROVED: { text: 'Aprobată', color: '#2E7D32' },
    REJECTED: { text: 'Respinsă', color: '#C62828' },
}

export default function TimeOffScreen({ user }) {
    const today = new Date()

    // formularul
    const [startDate, setStartDate] = useState(today)
    const [endDate, setEndDate] = useState(today)
    const [reason, setReason] = useState('')
    const [sending, setSending] = useState(false)

    // lista cererilor
    const [requests, setRequests] = useState([])
    const [refreshing, setRefreshing] = useState(false)

    async function load() {
        try {
            const response = await api.get(`/timeoff/employee/${user.id}`)
            setRequests(response.data)
        } catch (e) {
            Alert.alert('Eroare', 'Nu am putut încărca cererile. Verifică conexiunea la server.')
        }
    }

    useEffect(() => {
        load()
    }, [])

    async function onRefresh() {
        setRefreshing(true)
        await load()
        setRefreshing(false)
    }

    // dacă alegi un început după final, mutăm și finalul
    function onStartChange(event, date) {
        if (!date) return
        setStartDate(date)
        if (date > endDate) setEndDate(date)
    }

    function onEndChange(event, date) {
        if (date) setEndDate(date)
    }

    async function send() {
        setSending(true)
        try {
            await api.post('/timeoff', {
                employee: { id: user.id },
                startDate: toIso(startDate),
                endDate: toIso(endDate),
                reason: reason.trim() || null,
            })
            setReason('')
            Alert.alert('Trimis ✅', 'Cererea ta a fost trimisă managerului.')
            await load()
        } catch (e) {
            Alert.alert('Nu s-a putut trimite', e.response?.data?.message || 'Verifică conexiunea la server.')
        } finally {
            setSending(false)
        }
    }

    // fereastră de confirmare înainte de retragere
    function withdraw(request) {
        Alert.alert(
            'Retragi cererea?',
            `${formatShort(request.startDate)} – ${formatShort(request.endDate)}`,
            [
                { text: 'Nu', style: 'cancel' },
                {
                    text: 'Da, retrage',
                    style: 'destructive',
                    onPress: async () => {
                        try {
                            await api.delete(`/timeoff/${request.id}`)
                            await load()
                        } catch (e) {
                            Alert.alert('Eroare', e.response?.data?.message || 'Nu am putut retrage cererea.')
                        }
                    },
                },
            ],
        )
    }

    const totalDays = daysBetween(toIso(startDate), toIso(endDate))

    return (
        <ScrollView
            contentContainerStyle={styles.container}
            refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
            keyboardShouldPersistTaps="handled"
        >
            {/* ===== formularul ===== */}
            <View style={styles.card}>
                <Text style={styles.cardTitle}>Cere liber</Text>

                <View style={styles.row}>
                    <Text style={styles.label}>De la</Text>
                    <DateTimePicker
                        value={startDate}
                        mode="date"
                        display="compact"
                        minimumDate={today}
                        locale="ro-RO"
                        onChange={onStartChange}
                    />
                </View>

                <View style={styles.row}>
                    <Text style={styles.label}>Până la</Text>
                    <DateTimePicker
                        value={endDate}
                        mode="date"
                        display="compact"
                        minimumDate={startDate}
                        locale="ro-RO"
                        onChange={onEndChange}
                    />
                </View>

                <TextInput
                    style={styles.input}
                    placeholder="Motiv (opțional), ex: vacanță"
                    value={reason}
                    onChangeText={setReason}
                />

                <Text style={styles.total}>
                    Total: <Text style={{ fontWeight: 'bold' }}>{totalDays}</Text> {totalDays === 1 ? 'zi' : 'zile'}
                </Text>

                <Pressable
                    style={({ pressed }) => [styles.button, (pressed || sending) && { opacity: 0.7 }]}
                    onPress={send}
                    disabled={sending}
                >
                    {sending
                        ? <ActivityIndicator color="white" />
                        : <Text style={styles.buttonText}>Trimite cererea</Text>}
                </Pressable>
            </View>

            {/* ===== lista cererilor ===== */}
            <Text style={styles.sectionTitle}>Cererile mele</Text>

            {requests.length === 0 && <Text style={styles.empty}>Nu ai trimis nicio cerere.</Text>}

            {requests.map(r => (
                <View key={r.id} style={styles.card}>
                    <View style={styles.rowBetween}>
                        <Text style={styles.period}>
                            {formatShort(r.startDate)} – {formatShort(r.endDate)}
                        </Text>
                        <View style={[styles.badge, { backgroundColor: STATUS[r.status].color }]}>
                            <Text style={styles.badgeText}>{STATUS[r.status].text}</Text>
                        </View>
                    </View>

                    <Text style={styles.details}>
                        {daysBetween(r.startDate, r.endDate)} zile{r.reason ? ` · ${r.reason}` : ''}
                    </Text>

                    {r.status === 'PENDING' && (
                        <Pressable onPress={() => withdraw(r)}>
                            <Text style={styles.withdraw}>Retrage cererea</Text>
                        </Pressable>
                    )}
                </View>
            ))}
        </ScrollView>
    )
}

const styles = StyleSheet.create({
    container: { padding: 20 },
    card: { backgroundColor: 'white', borderRadius: 16, padding: 16, marginBottom: 12 },
    cardTitle: { fontSize: 20, fontWeight: 'bold', marginBottom: 12 },
    row: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 },
    rowBetween: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
    label: { fontSize: 16 },
    input: {
        borderWidth: 1,
        borderColor: '#ddd',
        borderRadius: 10,
        padding: 12,
        fontSize: 16,
        marginTop: 4,
    },
    total: { marginTop: 10, color: '#555' },
    button: { backgroundColor: '#1976d2', borderRadius: 12, padding: 14, alignItems: 'center', marginTop: 14 },
    buttonText: { color: 'white', fontSize: 16, fontWeight: '600' },
    sectionTitle: { fontSize: 18, fontWeight: 'bold', marginTop: 10, marginBottom: 10 },
    empty: { color: 'gray' },
    period: { fontSize: 16, fontWeight: '600', flexShrink: 1 },
    badge: { borderRadius: 10, paddingHorizontal: 10, paddingVertical: 4, marginLeft: 8 },
    badgeText: { color: 'white', fontSize: 12, fontWeight: '600' },
    details: { color: 'gray', marginTop: 6 },
    withdraw: { color: '#C62828', marginTop: 10, fontWeight: '600' },
})