import { useEffect, useState } from 'react'
import { View, Text, FlatList, Pressable, ActivityIndicator, StyleSheet } from 'react-native'
import { Ionicons } from '@expo/vector-icons'
import { api } from '../config'

export default function LoginScreen({ onLogin }) {
    const [employees, setEmployees] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        api
            .get('/employee')
            .then(response => setEmployees(response.data.filter(e => e.role === 'STAFF')))
            .catch(() => setError('Nu mă pot conecta la server. Verifică IP-ul din config.js și Wi-Fi-ul.'))
            .finally(() => setLoading(false))
    }, [])

    return (
        <View style={styles.container}>
            <Ionicons name="calendar" size={56} color="#1976d2" />
            <Text style={styles.title}>Cine ești?</Text>
            <Text style={styles.subtitle}>Alege-ți numele ca să intri</Text>

            {loading && <ActivityIndicator size="large" style={{ marginTop: 30 }} />}
            {error !== '' && <Text style={styles.error}>{error}</Text>}

            <FlatList
                data={employees}
                keyExtractor={item => String(item.id)}
                style={{ width: '100%', marginTop: 20 }}
                renderItem={({ item }) => (
                    <Pressable
                        style={({ pressed }) => [styles.card, pressed && styles.cardPressed]}
                        onPress={() => onLogin(item)}
                    >
                        <View style={{ flex: 1 }}>
                            <Text style={styles.name}>{item.name}</Text>
                            <Text style={styles.position}>{item.position}</Text>
                        </View>
                        <Ionicons name="chevron-forward" size={20} color="gray" />
                    </Pressable>
                )}
            />
        </View>
    )
}

const styles = StyleSheet.create({
    container: { flex: 1, alignItems: 'center', paddingTop: 90, paddingHorizontal: 20, backgroundColor: '#F6F4FA' },
    title: { fontSize: 28, fontWeight: 'bold', marginTop: 10 },
    subtitle: { color: 'gray', marginTop: 4 },
    error: { color: '#C62828', marginTop: 20, textAlign: 'center' },
    card: {
        flexDirection: 'row',
        alignItems: 'center',
        backgroundColor: 'white',
        padding: 16,
        borderRadius: 12,
        marginBottom: 10,
    },
    cardPressed: { opacity: 0.6 },
    name: { fontSize: 17, fontWeight: '600' },
    position: { color: 'gray', marginTop: 2 },
})