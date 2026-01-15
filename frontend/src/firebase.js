import { initializeApp } from "firebase/app";
import { initializeFirestore } from "firebase/firestore";

// 👇 PUNE DATELE REALE AICI (doar pentru test)
// Your web app's Firebase configuration
// For Firebase JS SDK v7.20.0 and later, measurementId is optional
const firebaseConfig = {
  apiKey: "AIzaSyCtP_KuJYy4NXh9Dz1BkNeKCTJSKZSJoFM",
  authDomain: "shop-chat-b30c9.firebaseapp.com",
  projectId: "shop-chat-b30c9",
  storageBucket: "shop-chat-b30c9.firebasestorage.app",
  messagingSenderId: "182139150383",
  appId: "1:182139150383:web:7e3556b8b5f8e06befa6da",
  measurementId: "G-9N5F4CGC0X"
};
const app = initializeApp(firebaseConfig);

// Păstrăm setarea pentru conexiune stabilă
export const db = initializeFirestore(app, {
    experimentalForceLongPolling: true,
});

console.log("Firebase conectat la proiectul:", firebaseConfig.projectId);