import {
	createContext,
	useCallback,
	useContext,
	useEffect,
	useMemo,
	useState,
	type MouseEvent,
	type ReactNode
} from 'react';

export interface NavigateOptions {
	replace?: boolean;
}

export type NavigateFunction = (to: string, options?: NavigateOptions) => void;

export interface LocationState {
	pathname: string;
	search: string;
	hash: string;
}

interface RouterContextValue {
	location: LocationState;
	navigate: NavigateFunction;
}

const RouterContext = createContext<RouterContextValue | null>(null);

const locationSubscribers = new Set<(loc: LocationState) => void>();

function readWindowLocation(): LocationState {
	return {
		pathname: window.location.pathname,
		search: window.location.search,
		hash: window.location.hash
	};
}

function notifyLocationSubscribers(): void {
	const next = readWindowLocation();
	locationSubscribers.forEach((listener) => listener(next));
}

export function navigateTo(to: string, options?: NavigateOptions): void {
	if (options?.replace) {
		window.history.replaceState({}, '', to);
	} else {
		window.history.pushState({}, '', to);
	}
	notifyLocationSubscribers();
	window.dispatchEvent(new PopStateEvent('popstate'));
}

export function RouterProvider({ children }: { children: ReactNode }) {
	const [location, setLocation] = useState<LocationState>(readWindowLocation);

	useEffect(() => {
		const updateLocation = (nextLoc?: LocationState) => {
			setLocation(nextLoc ?? readWindowLocation());
		};
		locationSubscribers.add(updateLocation);

		const handlePopState = () => {
			setLocation(readWindowLocation());
		};
		window.addEventListener('popstate', handlePopState);

		// Sync immediately in case a child effect navigated before this effect mounted
		setLocation(readWindowLocation());

		return () => {
			locationSubscribers.delete(updateLocation);
			window.removeEventListener('popstate', handlePopState);
		};
	}, []);

	const navigate = useCallback<NavigateFunction>((to, options) => {
		navigateTo(to, options);
		setLocation(readWindowLocation());
	}, []);

	const value = useMemo(() => ({ location, navigate }), [location, navigate]);

	return <RouterContext.Provider value={value}>{children}</RouterContext.Provider>;
}

export function useLocation(): LocationState {
	const ctx = useContext(RouterContext);
	if (!ctx) {
		throw new Error('useLocation must be used within a RouterProvider');
	}
	return ctx.location;
}

export function useNavigate(): NavigateFunction {
	const ctx = useContext(RouterContext);
	if (!ctx) {
		throw new Error('useNavigate must be used within a RouterProvider');
	}
	return ctx.navigate;
}

export function useSearchParams(): [
	URLSearchParams,
	(nextInit: URLSearchParams | Record<string, string>, options?: NavigateOptions) => void
] {
	const { pathname, search } = useLocation();
	const navigate = useNavigate();

	const searchParams = useMemo(() => new URLSearchParams(search), [search]);

	const setSearchParams = useCallback(
		(nextInit: URLSearchParams | Record<string, string>, options?: NavigateOptions) => {
			const params =
				nextInit instanceof URLSearchParams
					? nextInit
					: new URLSearchParams(Object.entries(nextInit));
			const query = params.toString();
			navigate(query ? `${pathname}?${query}` : pathname, options);
		},
		[navigate, pathname]
	);

	return [searchParams, setSearchParams];
}

export function Navigate({ to, replace = false }: { to: string; replace?: boolean }) {
	const navigate = useNavigate();

	useEffect(() => {
		navigate(to, { replace });
	}, [navigate, to, replace]);

	return null;
}

interface LinkProps extends React.AnchorHTMLAttributes<HTMLAnchorElement> {
	to: string;
	replace?: boolean;
}

export function Link({ to, replace, onClick, children, ...rest }: LinkProps) {
	const navigate = useNavigate();

	function handleClick(e: MouseEvent<HTMLAnchorElement>) {
		onClick?.(e);
		if (
			e.defaultPrevented ||
			e.button !== 0 ||
			e.metaKey ||
			e.altKey ||
			e.ctrlKey ||
			e.shiftKey ||
			rest.target === '_blank'
		) {
			return;
		}
		e.preventDefault();
		navigate(to, { replace });
	}

	return (
		<a href={to} onClick={handleClick} {...rest}>
			{children}
		</a>
	);
}
