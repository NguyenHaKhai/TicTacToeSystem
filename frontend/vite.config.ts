import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

const BACKEND_TARGET = 'http://localhost:8080';

// https://vite.dev/config/
export default defineConfig({
	plugins: [react(), tailwindcss()],
	define: {
		// Polyfill global for STOMP/SockJS
		global: 'window'
	},
	server: {
		port: 5173,
		proxy: {
			'/api': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/oauth2/authorization': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/login/oauth2': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/create-room': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/join': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/boards': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/start': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/move': {
				target: BACKEND_TARGET,
				changeOrigin: true
			},
			'/ws-tictactoe': {
				target: BACKEND_TARGET,
				ws: true,
				changeOrigin: true
			},
			'/ws': {
				target: BACKEND_TARGET,
				ws: true,
				changeOrigin: true
			}
		}
	}
});
