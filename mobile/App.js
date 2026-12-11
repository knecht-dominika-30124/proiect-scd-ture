import { useEffect, useState } from 'react'
import { View, Text, Pressable, ActivityIndicator, StyleSheet } from 'react-native'
import { StatusBar } from 'expo-status-bar'
import { Ionicons } from '@expo/vector-icons'
import AsyncStorage from '@react-native-async-storage/async-storage'
import LoginScreen from './screens/LoginScreen'
import ShiftsScreen from './screens/ShiftsScreen'
import TimeOffScreen from './screens/TimeOffScreen'

const TABS = [
  { key: 'shifts', label: 'Ture', icon: 'calendar' },
  { key: 'timeoff', label: 'Concediu', icon: 'airplane' },
  { key: 'notifications', label: 'Notificări', icon: 'notifications' },
]

export default function App() {
  const [user, setUser] = useState(null)
  const [ready, setReady] = useState(false)
  const [tab, setTab] = useState('shifts')

  // la pornire: eram deja logată?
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
    setTab('shifts')
    await AsyncStorage.removeItem('currentUser')
  }

  // cât timp citim din memoria telefonului
  if (!ready) {
    return (
        <View style={styles.center}>
          <ActivityIndicator size="large" />
        </View>
    )
  }

  // nimeni logat → ecranul de login
  if (!user) {
    return (
        <>
          <LoginScreen onLogin={login} />
          <StatusBar style="dark" />
        </>
    )
  }

  return (
      <View style={styles.container}>
        {/* bara de sus */}
        <View style={styles.header}>
          <Text style={styles.hello}>Bună, {user.name.split(' ')[0]}! 👋</Text>
          <Pressable onPress={logout}>
            <Text style={styles.logout}>Ieșire</Text>
          </Pressable>
        </View>

        {/* ecranul tab-ului ales */}
        <View style={{ flex: 1 }}>
          {tab === 'shifts' && <ShiftsScreen user={user} />}
          {tab === 'timeoff' && <Text style={styles.soon}>        {tab === 'timeoff' && <TimeOffScreen user={user} />}</Text>}
          {tab === 'notifications' && <Text style={styles.soon}>În curând 🔔</Text>}
        </View>

        {/* meniul de jos */}
        <View style={styles.tabBar}>
          {TABS.map(t => {
            const active = tab === t.key
            return (
                <Pressable key={t.key} style={styles.tab} onPress={() => setTab(t.key)}>
                  <Ionicons name={active ? t.icon : `${t.icon}-outline`} size={24} color={active ? '#1976d2' : 'gray'} />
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
  soon: { textAlign: 'center', marginTop: 40, fontSize: 18, color: 'gray' },
  tabBar: {
    flexDirection: 'row',
    backgroundColor: 'white',
    borderTopWidth: 1,
    borderTopColor: '#e0e0e0',
    paddingBottom: 28, // loc pentru bara de jos a iPhone-ului
    paddingTop: 8,
  },
  tab: { flex: 1, alignItems: 'center' },
  tabLabel: { fontSize: 12, color: 'gray', marginTop: 2 },
  tabLabelActive: { color: '#1976d2', fontWeight: '600' },
})