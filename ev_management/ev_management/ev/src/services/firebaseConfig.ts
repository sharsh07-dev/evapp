/// <reference types="vite/client" />
import { initializeApp, getApps } from 'firebase/app';
import { getAnalytics, isSupported, type Analytics } from 'firebase/analytics';
import { getFirestore } from 'firebase/firestore';
import { getDatabase } from 'firebase/database';
import { getAuth } from 'firebase/auth';
import { getStorage } from 'firebase/storage';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyAPKLGXqauij7UPLAUlOsa_qVLboaO_aQk',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'evseva-3f25f.firebaseapp.com',
  databaseURL: import.meta.env.VITE_FIREBASE_DATABASE_URL || 'https://evseva-3f25f-default-rtdb.firebaseio.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'evseva-3f25f',
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'evseva-3f25f.firebasestorage.app',
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '637441924576',
  appId: import.meta.env.VITE_FIREBASE_APP_ID || '1:637441924576:web:3cb833ffc7e9c2fd5cdf85',
  measurementId: import.meta.env.VITE_FIREBASE_MEASUREMENT_ID || 'G-KFB3WKGMFY',
};

const app = getApps().length ? getApps()[0] : initializeApp(firebaseConfig);

let analyticsInstance: Analytics | null = null;
if (typeof window !== 'undefined') {
  isSupported()
    .then((supported) => {
      if (supported) {
        analyticsInstance = getAnalytics(app);
      }
    })
    .catch(() => {
      analyticsInstance = null;
    });
}

export const fbAuth = getAuth(app);
export const fbDb = getFirestore(app);
export const fbRtdb = getDatabase(app);
export const fbStorage = getStorage(app);
export const getFbAnalytics = () => analyticsInstance;
export default app;
