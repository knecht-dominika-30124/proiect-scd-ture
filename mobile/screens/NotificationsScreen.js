import { View, Text, FlatList, Pressable, StyleSheet } from 'react-native'

function formatDateTime(value) {
    return new Date(value).toLocaleString('ro-RO', {
        day: 'numeric',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
    })
}

export default function NotificationsScreen({ notifications, unreadCount, onMarkSeen, onMarkAllSeen, onRefresh }) {
    return (
        <FlatList
            data={notifications}
            keyExtractor={item => String(item.id)}
            contentContainerStyle={styles.container}
            refreshing={false}
            onRefresh={onRefresh}
            ListHeaderComponent={
                unreadCount > 0 ? (
                    <Pressable onPress={onMarkAllSeen}>
                        <Text style={styles.markAll}>Marchează toate ca citite ({unreadCount})</Text>
                    </Pressable>
                ) : null
            }
            ListEmptyComponent={<Text style={styles.empty}>Nu ai nicio notificare. 🔕</Text>}
            renderItem={({ item }) => (
                <Pressable
                    style={({ pressed }) => [styles.card, !item.seen && styles.unread, pressed && { opacity: 0.7 }]}
                    onPress={() => onMarkSeen(item)}
                >
                    {!item.seen && <View style={styles.dot} />}
                    <View style={{ flex: 1 }}>
                        <Text style={[styles.message, !item.seen && { fontWeight: '600' }]}>{item.message}</Text>
                        <Text style={styles.date}>{formatDateTime(item.createdOn)}</Text>
                    </View>
                </Pressable>
            )}
        />
    )
}

const styles = StyleSheet.create({
    container: { padding: 20 },
    markAll: { color: '#1976d2', fontWeight: '600', marginBottom: 12, textAlign: 'right' },
    empty: { color: 'gray', textAlign: 'center', marginTop: 40, fontSize: 16 },
    card: {
        flexDirection: 'row',
        alignItems: 'center',
        backgroundColor: 'white',
        borderRadius: 12,
        padding: 14,
        marginBottom: 8,
    },
    unread: { backgroundColor: '#E8F1FB' },
    dot: { width: 10, height: 10, borderRadius: 5, backgroundColor: '#1976d2', marginRight: 10 },
    message: { fontSize: 15 },
    date: { color: 'gray', fontSize: 12, marginTop: 4 },
})