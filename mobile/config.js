import axios from 'axios'

// ⚠️ IP-ul laptopului (îl afli cu `ipconfig`).
// Se poate schimba când schimbi rețeaua Wi-Fi: dacă aplicația nu se mai conectează, actualizează-l aici.
export const SERVER = 'http://192.168.1.102:8083'

export const api = axios.create({
    baseURL: SERVER,
    timeout: 10000, // dacă serverul nu răspunde în 10 secunde, renunțăm
})