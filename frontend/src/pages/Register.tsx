import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { ShieldCheck, Mail, Lock, ArrowRight, Crown, Sparkles } from 'lucide-react'
import { apiClient } from '../config/api'

const languages = [
  { code: 'en', label: 'EN' },
  { code: 'ar', label: 'عربي' },
  { code: 'ur', label: 'اردو' }
]

export default function Register() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const selectedPlan =
    searchParams.get('plan') || localStorage.getItem('selectedPlan') || 'FREE'

  function handleLanguageChange(code: string) {
    i18n.changeLanguage(code)
    localStorage.setItem('lang', code)
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (password !== confirm) {
      setError(t('auth.passwordMismatch'))
      return
    }
    setLoading(true)
    setError(null)
    try {
      const res = await apiClient.register({ email, password })
      const { token, email: userEmail } = res.data
      localStorage.setItem('token', token)
      localStorage.setItem('email', userEmail)
      localStorage.setItem('selectedPlan', selectedPlan)
      navigate('/onboard')
    } catch (err: unknown) {
      const apiMsg =
        typeof err === 'object' &&
        err !== null &&
        'response' in err &&
        typeof (err as { response?: { data?: { error?: string } } }).response?.data?.error === 'string'
          ? (err as { response: { data: { error: string } } }).response.data.error
          : null
      setError(apiMsg || t('auth.registerError'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen w-full bg-slate-200/70 flex justify-center sm:py-6">
      <div className="w-full max-w-[430px] min-h-screen sm:min-h-[840px] sm:rounded-[2.25rem] bg-[#F8FAFC] sm:border sm:border-slate-200/90 shadow-2xl shadow-slate-900/10 flex flex-col justify-between overflow-hidden">
        <div>
          <div className="bg-gradient-to-br from-slate-950 via-slate-900 to-emerald-950 text-white px-6 pt-7 pb-9 rounded-b-[2rem] shadow-lg">
            <div className="flex items-center justify-between gap-2 mb-5">
              <button
                type="button"
                onClick={() => navigate('/welcome')}
                className="inline-flex items-center gap-1.5 bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-400/30 text-emerald-300 text-[11px] font-semibold px-3 py-1 rounded-full transition"
              >
                {selectedPlan === 'ANNUAL' ? (
                  <>
                    <Crown className="w-3.5 h-3.5 text-amber-300" />
                    <span>{t('plan.annual')}</span>
                  </>
                ) : (
                  <>
                    <Sparkles className="w-3.5 h-3.5 text-emerald-400" />
                    <span>{t('plan.free')}</span>
                  </>
                )}
              </button>

              <div
                dir="ltr"
                className="inline-flex rounded-xl bg-white/10 p-0.5 border border-white/10"
                role="group"
                aria-label="Language switcher"
              >
                {languages.map((lang) => (
                  <button
                    key={lang.code}
                    type="button"
                    onClick={() => handleLanguageChange(lang.code)}
                    className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold transition ${
                      i18n.language === lang.code
                        ? 'bg-white text-slate-900 shadow-sm'
                        : 'text-slate-300 hover:text-white'
                    }`}
                  >
                    {lang.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="inline-flex items-center gap-1 text-[11px] text-emerald-300/90 mb-1">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>ZATCA Phase 2 · FATOORA</span>
            </div>
            <h1 className="text-2xl font-bold tracking-tight">{t('auth.registerTitle')}</h1>
            <p className="text-xs text-slate-300 mt-1">{t('auth.registerSubtitle')}</p>
          </div>

          <form onSubmit={handleSubmit} className="px-6 -mt-5 space-y-4">
            <div className="bg-white border border-slate-200/90 rounded-3xl p-6 shadow-md space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
                  {t('auth.email')}
                </label>
                <div className="relative">
                  <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    required
                    dir="ltr"
                    placeholder="owner@shop.sa"
                    className="w-full bg-slate-50 border border-slate-200 rounded-xl pl-10 pr-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600 focus:bg-white transition"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
                  {t('auth.password')}
                </label>
                <div className="relative">
                  <Lock className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                  <input
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    required
                    minLength={6}
                    dir="ltr"
                    placeholder="••••••••"
                    className="w-full bg-slate-50 border border-slate-200 rounded-xl pl-10 pr-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600 focus:bg-white transition"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
                  {t('auth.confirmPassword')}
                </label>
                <div className="relative">
                  <Lock className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                  <input
                    type="password"
                    value={confirm}
                    onChange={(e) => setConfirm(e.target.value)}
                    required
                    minLength={6}
                    dir="ltr"
                    placeholder="••••••••"
                    className="w-full bg-slate-50 border border-slate-200 rounded-xl pl-10 pr-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-600 focus:bg-white transition"
                  />
                </div>
              </div>

              {error && (
                <div className="bg-red-50 border border-red-200 text-red-700 text-xs rounded-xl p-3">
                  {error}
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="w-full bg-gradient-to-r from-emerald-700 to-teal-600 hover:from-emerald-800 hover:to-teal-700 text-white rounded-2xl py-3.5 font-semibold shadow-lg shadow-emerald-700/20 disabled:opacity-60 active:scale-[0.98] transition flex items-center justify-center gap-2"
              >
                <span>{loading ? t('auth.registering') : t('auth.register')}</span>
                <ArrowRight className="w-4 h-4 rtl-flip" />
              </button>
            </div>
          </form>
        </div>

        <div className="p-6 text-center space-y-2">
          <div className="text-sm text-slate-500">
            {t('auth.haveAccount')}{' '}
            <button
              type="button"
              onClick={() => navigate('/login')}
              className="font-bold text-emerald-700 hover:text-emerald-800"
            >
              {t('auth.login')}
            </button>
          </div>
          <div className="text-[11px] text-slate-400">
            Step 1 of 2 · Next: ZATCA EGS Unit Onboarding
          </div>
        </div>
      </div>
    </div>
  )
}