interface LoadingSkeletonProps {
	label?: string;
	variant?: 'dashboard' | 'auth';
}

export function LoadingSkeleton({
	label = 'Loading your workspace...',
	variant = 'dashboard'
}: LoadingSkeletonProps) {
	return (
		<main className="app-shell" aria-busy="true" aria-live="polite">
			<span className="visually-hidden">{label}</span>

			<div className="top-nav-skeleton" aria-hidden="true">
				<div className="skeleton-block skeleton-pill" />
				<div className="skeleton-block skeleton-btn-sm" />
			</div>

			<header aria-hidden="true">
				<div className="skeleton-block skeleton-eyebrow" />
				<div className="skeleton-block skeleton-title" />
				<div className="skeleton-block skeleton-title-short" />
			</header>

			{variant === 'dashboard' ? (
				<section aria-hidden="true">
					<div className="mode-tabs">
						<div className="skeleton-block skeleton-tab" />
						<div className="skeleton-block skeleton-tab" />
					</div>
					<div className="skeleton-block skeleton-status" />
					<div className="board">
						{Array.from({ length: 9 }).map((_, idx) => (
							<div key={idx} className="skeleton-block skeleton-cell" />
						))}
					</div>
				</section>
			) : (
				<section className="auth-card" aria-hidden="true">
					<div className="skeleton-block skeleton-input" />
					<div className="skeleton-block skeleton-input" />
					<div className="skeleton-block skeleton-button" />
				</section>
			)}
		</main>
	);
}
