import {
	createContext,
	useCallback,
	useContext,
	useEffect,
	useMemo,
	useRef,
	useState,
	type ReactNode
} from 'react';

export type ToastTone = 'error' | 'success' | 'info';

export interface ToastItem {
	id: string;
	message: string;
	tone: ToastTone;
	durationMs: number;
}

interface ToastContextValue {
	showToast: (message: string, tone?: ToastTone, durationMs?: number) => void;
	dismissToast: (id: string) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

interface SingleToastProps {
	toast: ToastItem;
	onDismiss: (id: string, wasFocused: boolean) => void;
	registerRef: (id: string, el: HTMLButtonElement | null) => void;
}

function SingleToast({ toast, onDismiss, registerRef }: SingleToastProps) {
	const popoverRef = useRef<HTMLDivElement | null>(null);
	const closeBtnRef = useRef<HTMLButtonElement | null>(null);
	const [isPaused, setIsPaused] = useState(false);

	useEffect(() => {
		const el = popoverRef.current;
		if (el && typeof el.showPopover === 'function') {
			try {
				el.showPopover();
			} catch {
				// Ignore if already open or unsupported in environment
			}
		}
	}, []);

	useEffect(() => {
		registerRef(toast.id, closeBtnRef.current);
		return () => registerRef(toast.id, null);
	}, [toast.id, registerRef]);

	useEffect(() => {
		if (isPaused || toast.durationMs <= 0) return;
		const timer = window.setTimeout(() => {
			const hasFocusInside = Boolean(
				popoverRef.current && popoverRef.current.contains(document.activeElement)
			);
			if (!hasFocusInside) {
				onDismiss(toast.id, false);
			}
		}, toast.durationMs);

		return () => window.clearTimeout(timer);
	}, [isPaused, onDismiss, toast.durationMs, toast.id]);

	const toneBadge =
		toast.tone === 'error' ? 'AUTH ERROR' : toast.tone === 'success' ? 'SUCCESS' : 'NOTICE';

	return (
		<div
			ref={popoverRef}
			{...({ popover: 'manual' } as Record<string, string>)}
			className={`toast-item toast-${toast.tone}`}
			onFocusCapture={() => setIsPaused(true)}
			onBlurCapture={(e) => {
				if (!e.currentTarget.contains(e.relatedTarget as Node | null)) {
					setIsPaused(false);
				}
			}}
			onMouseEnter={() => setIsPaused(true)}
			onMouseLeave={() => setIsPaused(false)}
		>
			<div className="toast-content">
				<span className="toast-badge" aria-hidden="true">
					{toneBadge}
				</span>
				<p className="toast-message">{toast.message}</p>
			</div>
			<button
				ref={closeBtnRef}
				type="button"
				className="toast-close"
				onClick={() => {
					const wasFocused = Boolean(
						popoverRef.current && popoverRef.current.contains(document.activeElement)
					);
					onDismiss(toast.id, wasFocused);
				}}
			>
				Dismiss
			</button>
		</div>
	);
}

export function ToastProvider({ children }: { children: ReactNode }) {
	const [toasts, setToasts] = useState<ToastItem[]>([]);
	const [liveAnnouncement, setLiveAnnouncement] = useState('');
	const closeButtonRefs = useRef<Map<string, HTMLButtonElement>>(new Map());
	const priorFocusRef = useRef<HTMLElement | null>(null);

	const registerRef = useCallback((id: string, el: HTMLButtonElement | null) => {
		if (el) {
			closeButtonRefs.current.set(id, el);
		} else {
			closeButtonRefs.current.delete(id);
		}
	}, []);

	const dismissToast = useCallback((id: string, wasFocused = false) => {
		setToasts((prev) => {
			const idx = prev.findIndex((t) => t.id === id);
			const next = prev.filter((t) => t.id !== id);
			if (wasFocused) {
				window.requestAnimationFrame(() => {
					const fallbackToast = next[idx] ?? next[idx - 1];
					if (fallbackToast) {
						closeButtonRefs.current.get(fallbackToast.id)?.focus();
					} else if (
						priorFocusRef.current &&
						document.body.contains(priorFocusRef.current)
					) {
						priorFocusRef.current.focus();
					}
				});
			}
			return next;
		});
	}, []);

	const showToast = useCallback(
		(message: string, tone: ToastTone = 'error', durationMs = 6000) => {
			if (document.activeElement instanceof HTMLElement) {
				priorFocusRef.current = document.activeElement;
			}
			const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;

			setToasts((prev) => {
				// Avoid stacking duplicate identical messages simultaneously
				const filtered = prev.filter((item) => item.message !== message);
				return [...filtered, { id, message, tone, durationMs }];
			});

			const docWithAriaNotify = document as Document & {
				ariaNotify?: (announcement: string) => void;
			};
			if (typeof docWithAriaNotify.ariaNotify === 'function') {
				docWithAriaNotify.ariaNotify(message);
			} else {
				setLiveAnnouncement(message);
			}
		},
		[]
	);

	const value = useMemo(
		() => ({
			showToast,
			dismissToast: (id: string) => dismissToast(id, false)
		}),
		[showToast, dismissToast]
	);

	return (
		<ToastContext.Provider value={value}>
			{children}
			{liveAnnouncement && (
				<p className="visually-hidden">Screen reader announcements</p>
			)}
			<div id="toast-live-region" aria-live="assertive" className="visually-hidden">
				{liveAnnouncement}
			</div>
			<div role="region" aria-label="Notifications" className="toast-region">
				{toasts.map((toast) => (
					<SingleToast
						key={toast.id}
						toast={toast}
						onDismiss={dismissToast}
						registerRef={registerRef}
					/>
				))}
			</div>
		</ToastContext.Provider>
	);
}

export function useToast(): ToastContextValue {
	const ctx = useContext(ToastContext);
	if (!ctx) {
		throw new Error('useToast must be used within a ToastProvider');
	}
	return ctx;
}
