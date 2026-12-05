export function register() {
  if ('serviceWorker' in navigator && process.env.NODE_ENV === 'production') {
    window.addEventListener('load', () => {
      navigator.serviceWorker
        .register('/sw.js')
        .then((reg) => console.log('LingoDrop Service Worker registered: ', reg.scope))
        .catch((err) => console.log('Service Worker registration failed: ', err));
    });
  }
}