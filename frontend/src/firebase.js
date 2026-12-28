import { initializeApp } from "firebase/app";
import { initializeFirestore } from "firebase/firestore";

// The API key identifies the project; access is controlled by Firestore rules.
const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: "shop-chat-b30c9.firebaseapp.com",
  projectId: "shop-chat-b30c9",
  storageBucket: "shop-chat-b30c9.firebasestorage.app",
  messagingSenderId: "182139150383",
  appId: "1:182139150383:web:7e3556b8b5f8e06befa6da"
};
const app = initializeApp(firebaseConfig);

// Păstrăm setarea pentru conexiune stabilă
export const db = initializeFirestore(app, {
    experimentalForceLongPolling: true,
});

console.log("Firebase conectat la proiectul:", firebaseConfig.projectId);
