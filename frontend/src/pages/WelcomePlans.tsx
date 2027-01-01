import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { ShieldCheck, Check, Crown, Sparkles, ArrowRight, LogIn } from 'lucide-react'

const languages = [
  { code: 'en', label: 'EN' },
  { code: 'ar', label: 'عربي' },
  { code: 'ur', label: 'اردو' }
]

export default function WelcomePlans() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()

  function handleLanguageChange(code: string) {
    i18n.changeLanguage(code)
    localStorage.setItem('lang', code)
  }

  function selectPlan(planType: 'FREE' | 'ANNUAL') {
    localStorage.setItem('selectedPlan', planType)
    navigate(`/register?plan=${planType}`)
  }

  return (
    <div className="min-h-screen w-full bg-slate-200/70 flex justify-center sm:py-6">
      <div className="w-full max-w-[430px] min-h-screen sm:min-h-[840px] sm:rounded-[2.25rem] bg-[#F8FAFC] sm:border sm:border-slate-200/90 shadow-2xl shadow-slate-900/10 flex flex-col justify-between overflow-hidden">
        <div>
          <div className="bg-gradient-to-br from-slate-950 via-slate-900 to-emerald-950 text-white px-6 pt-6 pb-10 rounded-b-[2rem] shadow-lg">
            <div className="flex items-center justify-between gap-2 mb-5">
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

              <button
                type="button"
                onClick={() => navigate('/login')}
                className="inline-flex items-center gap-1.5 bg-white/10 hover:bg-white/20 border border-white/15 text-white text-xs font-semibold px-3.5 py-1.5 rounded-xl transition"
              >
                <LogIn className="w-3.5 h-3.5 text-emerald-400 rtl-flip" />
                <span>{t('auth.login')}</span>
              </button>
            </div>

            <div className="inline-flex items-center gap-1.5 bg-emerald-500/15 border border-emerald-400/30 text-emerald-300 text-[11px] font-semibold px-3 py-1 rounded-full mb-3">
              <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
              <span>ZATCA Phase 2 · FATOORA</span>
            </div>

            <h1 className="text-2xl font-bold tracking-tight">{t('app.title')}</h1>
            <p className="text-xs text-slate-300 mt-1">{t('app.subtitle')}</p>
          </div>

          <div className="px-5 -mt-5 space-y-4">
            {/* FREE CARD */}
            <div className="bg-white border border-slate-200/90 rounded-3xl p-5 shadow-md space-y-4">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-emerald-700 bg-emerald-50 px-2.5 py-0.5 rounded-full">
                    <Sparkles className="w-3 h-3" />
                    <span>{t('plan.free')}</span>
                  </span>
                  <div className="text-2xl font-extrabold text-slate-900 mt-2">
                    0 <span className="text-xs font-semibold text-slate-500">{t('vat.sar')} / mo</span>
                  </div>
                </div>
                <span className="text-[11px] font-bold text-slate-600 bg-slate-100 px-2.5 py-1 rounded-lg">
                  20 {t('nav.invoice')} / mo
                </span>
              </div>

              <ul className="space-y-2 text-xs text-slate-600">
                <li className="flex items-center gap-2">
                  <Check className="w-4 h-4 text-emerald-600 shrink-0" />
                  <span>{t('home.issueInvoiceDesc')}</span>
                </li>
                <li className="flex items-center gap-2">
                  <Check className="w-4 h-4 text-emerald-600 shrink-0" />
                  <span>{t('home.scanReceiptDesc')}</span>
                </li>
              </ul>

              <button
                type="button"
                onClick={() => selectPlan('FREE')}
                className="w-full bg-slate-900 hover:bg-slate-800 text-white rounded-2xl py-3.5 text-sm font-semibold active:scale-[0.98] transition flex items-center justify-center gap-2"
              >
                <span>{t('plan.free')}</span>
                <ArrowRight className="w-4 h-4 rtl-flip" />
              </button>
            </div>

            {/* ANNUAL CARD */}
            <div className="bg-gradient-to-br from-emerald-950 via-slate-900 to-slate-950 text-white border border-emerald-500/35 rounded-3xl p-5 shadow-lg space-y-4">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-amber-300 bg-amber-400/15 border border-amber-400/25 px-2.5 py-0.5 rounded-full">
                    <Crown className="w-3 h-3" />
                    <span>{t('plan.annual')}</span>
                  </span>
                  <div className="text-xl font-extrabold text-white mt-2">
                    {t('plan.unlimited')}
                  </div>
                </div>
                <span className="text-[10px] font-bold uppercase tracking-wider bg-emerald-500/20 text-emerald-300 border border-emerald-400/30 px-2 py-1 rounded-lg">
                  No Overage Fees
                </span>
              </div>

              <p className="text-xs text-slate-300 leading-relaxed">
                {t('plan.upgradeDesc')}
              </p>

              <button
                type="button"
                onClick={() => selectPlan('ANNUAL')}
                className="w-full bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 text-slate-950 rounded-2xl py-3.5 text-sm font-bold shadow-lg shadow-emerald-500/20 active:scale-[0.98] transition flex items-center justify-center gap-2"
              >
                <span>{t('plan.upgradeAnnual')}</span>
                <ArrowRight className="w-4 h-4 rtl-flip" />
              </button>
            </div>
          </div>
        </div>

        <div className="p-5 text-center">
          <div className="text-xs text-slate-500">
            {t('auth.haveAccount')}{' '}
            <button
              type="button"
              onClick={() => navigate('/login')}
              className="font-bold text-emerald-700 hover:text-emerald-800"
            >
              {t('auth.login')}
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}