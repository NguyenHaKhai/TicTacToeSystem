import { useRef, useState, type SubmitEvent } from 'react';
import { useToast } from '../context/ToastContext';
import { Link } from '../router';
import { apiFetch } from '../utils/api';

export function ForgotPasswordPage() {
	const { showToast } = useToast();
	const [email, setEmail] = useState('');
	const [emailError, setEmailError] = useState('');
	const [formError, setFormError] = useState('');
	const [isSubmitted, setIsSubmitted] = useState(false);
	const [isSubmitting, setIsSubmitting] = useState(false);

	const emailInputRef = useRef<HTMLInputElement | null>(null);

	function validateEmail(value: string): string {
		const trimmed = value.trim();
		if (!trimmed) return 'Please enter your email address.';
		if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
			return 'Please enter a valid email address.';
		}
		return '';
	}

	async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
		e.preventDefault();
		setFormError('');

		const nextEmailErr = validateEmail(email);
		setEmailError(nextEmailErr);
		if (nextEmailErr) {
			emailInputRef.current?.focus();
			return;
		}

		setIsSubmitting(true);
		try {
			const response = await apiFetch('/api/auth/forgot-password', {
				method: 'POST',
				withCredentials: false,
				skipAuthRedirect: true,
				body: JSON.stringify({ email: email.trim() })
			});

			const payload = (await response.json().catch(() => ({}))) as {
				message?: string;
			};

			if (!response.ok) {
				const errMsg = payload.message || 'Unable to process password reset request.';
				setFormError(errMsg);
				showToast(errMsg, 'error');
				return;
			}

			setIsSubmitted(true);
			showToast('Check your email for a password reset link.', 'success');
		} catch {
			const netErr = 'Unable to reach the server. Please try again.';
			setFormError(netErr);
			showToast(netErr, 'error');
		} finally {
			setIsSubmitting(false);
		}
	}

	return (
		<main className="app-shell auth-shell">
			<header>
				<p className="eyebrow">Tic tac toe &bull; Account Recovery</p>
				<h1>Reset password.</h1>
			</header>

			<section className="auth-card" aria-labelledby="forgot-heading">
				<h2 id="forgot-heading" className="visually-hidden">
					Request a password reset link
				</h2>

				{isSubmitted ? (
					<div className="auth-banner auth-banner-success" role="status">
						<p className="banner-title">Check your email.</p>
						<p className="banner-body">
							If an account exists for <strong>{email.trim()}</strong>, we have sent a
							password reset link. The link expires in 15 minutes.
						</p>
					</div>
				) : (
					<>
						<p className="auth-lead">
							Enter the email address associated with your account and we&apos;ll send
							you a link to set a new password.
						</p>

						{formError && (
							<div className="auth-banner auth-banner-error" role="alert">
								<strong>Error:</strong> {formError}
							</div>
						)}

						<form
							className="auth-form"
							method="POST"
							action="/api/auth/forgot-password"
							noValidate
							onSubmit={handleSubmit}
						>
							<div className="form-field">
								<label htmlFor="forgot-email">
									Email address <span aria-hidden="true">*</span>
								</label>
								<input
									ref={emailInputRef}
									id="forgot-email"
									name="email"
									type="email"
									autoComplete="username"
									spellCheck={false}
									enterKeyHint="done"
									required
									value={email}
									aria-invalid={Boolean(emailError)}
									aria-describedby={emailError ? 'forgot-email-error' : undefined}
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
									<span id="forgot-email-error" className="field-error" role="alert">
										{emailError}
									</span>
								)}
							</div>

							<button type="submit" className="submit-btn" disabled={isSubmitting}>
								{isSubmitting ? 'Sending reset link...' : 'Send reset link'}
							</button>
						</form>
					</>
				)}

				<p className="auth-footer-text">
					Remembered your password?{' '}
					<Link to="/login" className="auth-link">
						Back to sign in
					</Link>
				</p>
			</section>
		</main>
	);
}
