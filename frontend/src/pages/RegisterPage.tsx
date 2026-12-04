import { useRef, useState, type SubmitEvent } from 'react';
import { LoadingSkeleton } from '../components/LoadingSkeleton';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Link, Navigate, useNavigate, useSearchParams } from '../router';
import { apiFetch } from '../utils/api';

function resolveSafeRedirect(redirectParam: string | null): string {
	if (!redirectParam) return '/dashboard';
	if (redirectParam.startsWith('/') && !redirectParam.startsWith('//')) {
		return redirectParam;
	}
	return '/dashboard';
}

export function RegisterPage() {
	const { user, isLoading, refreshUser } = useAuth();
	const { showToast } = useToast();
	const navigate = useNavigate();
	const [searchParams] = useSearchParams();

	const redirectTarget = resolveSafeRedirect(searchParams.get('redirect'));

	const [name, setName] = useState('');
	const [email, setEmail] = useState('');
	const [password, setPassword] = useState('');
	const [confirmPassword, setConfirmPassword] = useState('');
	const [showPassword, setShowPassword] = useState(false);

	const [emailError, setEmailError] = useState('');
	const [passwordError, setPasswordError] = useState('');
	const [confirmError, setConfirmError] = useState('');
	const [formError, setFormError] = useState('');
	const [isSubmitting, setIsSubmitting] = useState(false);

	const emailInputRef = useRef<HTMLInputElement | null>(null);
	const passwordInputRef = useRef<HTMLInputElement | null>(null);
	const confirmInputRef = useRef<HTMLInputElement | null>(null);

	if (isLoading) {
		return <LoadingSkeleton label="Checking session..." variant="auth" />;
	}

	if (user) {
		return <Navigate to={redirectTarget} replace />;
	}

	function validateEmail(value: string): string {
		const trimmed = value.trim();
		if (!trimmed) return 'Email address is required.';
		if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
			return 'Please enter a valid email address.';
		}
		return '';
	}

	function validatePassword(value: string): string {
		if (!value) return 'Password is required.';
		if (value.length < 6) {
			return 'Password must be at least 6 characters long.';
		}
		return '';
	}

	function validateConfirm(passVal: string, confirmVal: string): string {
		if (!confirmVal) return 'Please confirm your password.';
		if (passVal !== confirmVal) {
			return 'Passwords do not match.';
		}
		return '';
	}

	async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
		e.preventDefault();
		setFormError('');

		const nextEmailErr = validateEmail(email);
		const nextPassErr = validatePassword(password);
		const nextConfirmErr = validateConfirm(password, confirmPassword);

		setEmailError(nextEmailErr);
		setPasswordError(nextPassErr);
		setConfirmError(nextConfirmErr);

		if (nextEmailErr) {
			emailInputRef.current?.focus();
			return;
		}
		if (nextPassErr) {
			passwordInputRef.current?.focus();
			return;
		}
		if (nextConfirmErr) {
			confirmInputRef.current?.focus();
			return;
		}

		setIsSubmitting(true);
		try {
			const response = await apiFetch('/api/auth/register', {
				method: 'POST',
				skipAuthRedirect: true,
				body: JSON.stringify({
					email: email.trim(),
					password,
					name: name.trim() || undefined
				})
			});

			const payload = (await response.json().catch(() => ({}))) as {
				message?: string;
			};

			if (!response.ok) {
				const errMsg =
					payload.message || 'Could not create your account. Please try again.';
				setFormError(errMsg);
				showToast(errMsg, 'error');
				return;
			}

			await refreshUser();
			showToast('Account created! Welcome to Tic Tac Toe.', 'success', 4000);
			navigate(redirectTarget, { replace: true });
		} catch {
			const netErr = 'Unable to connect to the server. Please try again.';
			setFormError(netErr);
			showToast(netErr, 'error');
		} finally {
			setIsSubmitting(false);
		}
	}

	function handleGoogleSignUp() {
		window.location.href = '/oauth2/authorization/google';
	}

	const loginLink =
		redirectTarget !== '/dashboard'
			? `/login?redirect=${encodeURIComponent(redirectTarget)}`
			: '/login';

	return (
		<main className="app-shell auth-shell">
			<nav className="user-topbar" aria-label="Back navigation">
				<Link to="/dashboard" className="nav-btn">
					&larr; Play as guest
				</Link>
			</nav>
			<header>
				<p className="eyebrow">Tic tac toe &bull; New Player</p>
				<h1>Create account.</h1>
			</header>

			<section className="auth-card" aria-labelledby="register-heading">
				<h2 id="register-heading" className="visually-hidden">
					Create a new player account
				</h2>

				{formError && (
					<div className="auth-banner auth-banner-error" role="alert">
						<strong>Registration error:</strong> {formError}
					</div>
				)}

				<button
					type="button"
					className="google-btn"
					onClick={handleGoogleSignUp}
				>
					<svg
						aria-hidden="true"
						width="18"
						height="18"
						viewBox="0 0 24 24"
						fill="currentColor"
					>
						<path d="M21.35 11.1H12v2.9h5.35c-.25 1.4-1.05 2.6-2.25 3.4v2.8h3.6c2.1-1.95 3.3-4.85 3.3-8.3 0-.6-.05-1.2-.15-1.8z" />
						<path d="M12 21c2.95 0 5.45-.95 7.25-2.6l-3.6-2.8c-1 .65-2.25 1.05-3.65 1.05-2.8 0-5.2-1.9-6.05-4.45H2.25v2.85C4.05 18.65 7.75 21 12 21z" />
						<path d="M5.95 12.2c-.2-.65-.35-1.35-.35-2.2s.15-1.55.35-2.2V4.95H2.25C1.45 6.5 1 8.2 1 10s.45 3.5 1.25 5.05l3.7-2.85z" />
						<path d="M12 5.35c1.6 0 3.05.55 4.2 1.65l3.15-3.15C17.45 2.05 14.95 1 12 1 7.75 1 4.05 3.35 2.25 6.95l3.7 2.85C6.8 7.25 9.2 5.35 12 5.35z" />
					</svg>
					<span>Sign up with Google</span>
				</button>

				<div className="auth-divider" aria-hidden="true">
					<span>or register with email</span>
				</div>

				<form
					className="auth-form"
					method="POST"
					action="/api/auth/register"
					noValidate
					onSubmit={handleSubmit}
				>
					<div className="form-field">
						<label htmlFor="register-name">Display name (optional)</label>
						<input
							id="register-name"
							name="name"
							type="text"
							autoComplete="name"
							enterKeyHint="next"
							value={name}
							onChange={(e) => setName(e.target.value)}
						/>
					</div>

					<div className="form-field">
						<label htmlFor="register-email">
							Email address <span aria-hidden="true">*</span>
						</label>
						<input
							ref={emailInputRef}
							id="register-email"
							name="email"
							type="email"
							autoComplete="username"
							spellCheck={false}
							enterKeyHint="next"
							required
							value={email}
							aria-invalid={Boolean(emailError)}
							aria-describedby={emailError ? 'register-email-error' : undefined}
							onChange={(e) => {
								setEmail(e.target.value);
								if (emailError) setEmailError('');
								if (formError) setFormError('');
							}}
							onBlur={() => {
								if (email) setEmailError(validateEmail(email));
							}}
						/>
						{emailError && (
							<span id="register-email-error" className="field-error" role="alert">
								{emailError}
							</span>
						)}
					</div>

					<div className="form-field">
						<label htmlFor="register-password">
							Password <span aria-hidden="true">*</span>
						</label>
						<div className="password-input-row">
							<input
								ref={passwordInputRef}
								id="register-password"
								name="new-password"
								type={showPassword ? 'text' : 'password'}
								autoComplete="new-password"
								enterKeyHint="next"
								minLength={6}
								required
								value={password}
								aria-invalid={Boolean(passwordError)}
								aria-describedby={
									passwordError ? 'register-password-error' : 'register-password-hint'
								}
								onChange={(e) => {
									setPassword(e.target.value);
									if (passwordError) setPasswordError('');
									if (confirmError && confirmPassword === e.target.value) {
										setConfirmError('');
									}
								}}
								onBlur={() => {
									if (password) setPasswordError(validatePassword(password));
								}}
							/>
							<button
								type="button"
								className="password-toggle-btn"
								aria-pressed={showPassword}
								aria-label={showPassword ? 'Hide password' : 'Show password'}
								onClick={() => setShowPassword((prev) => !prev)}
							>
								{showPassword ? 'Hide' : 'Show'}
							</button>
						</div>
						<span id="register-password-hint" className="field-hint">
							At least 6 characters.
						</span>
						{passwordError && (
							<span id="register-password-error" className="field-error" role="alert">
								{passwordError}
							</span>
						)}
					</div>

					<div className="form-field">
						<label htmlFor="register-confirm-password">
							Confirm password <span aria-hidden="true">*</span>
						</label>
						<input
							ref={confirmInputRef}
							id="register-confirm-password"
							name="confirm-password"
							type={showPassword ? 'text' : 'password'}
							autoComplete="new-password"
							enterKeyHint="done"
							required
							value={confirmPassword}
							aria-invalid={Boolean(confirmError)}
							aria-describedby={confirmError ? 'register-confirm-error' : undefined}
							onChange={(e) => {
								setConfirmPassword(e.target.value);
								if (confirmError) setConfirmError('');
							}}
							onBlur={() => {
								if (confirmPassword) {
									setConfirmError(validateConfirm(password, confirmPassword));
								}
							}}
						/>
						{confirmError && (
							<span id="register-confirm-error" className="field-error" role="alert">
								{confirmError}
							</span>
						)}
					</div>

					<button type="submit" className="submit-btn" disabled={isSubmitting}>
						{isSubmitting ? 'Creating account...' : 'Create account'}
					</button>
				</form>

				<p className="auth-footer-text">
					Already have an account?{' '}
					<Link to={loginLink} className="auth-link">
						Sign in
					</Link>
				</p>
			</section>
		</main>
	);
}
