import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import {
  FilePlus2,
  QrCode,
  PieChart,
  ShieldCheck,
  ChevronRight,
  Landmark,
  Building2,
  Crown,
  LogOut,
  AlertTriangle
} from 'lucide-react'
import { apiClient, type VatSummary, type PlanStatus } from '../config/api'

const languages = [
  { code: 'en', label: 'EN' },
  { code: 'ar', label: 'عربي' },
  { code: 'ur', label: 'اردو' }
]

export default function Home() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const [vat, setVat] = useState<VatSummary | null>(null)
  const [plan, setPlan] = useState<PlanStatus | null>(null)

  const savedEgsId = localStorage.getItem('egsUnitId')
  const egsUnitId = Number(savedEgsId || '1')
  const businessName = localStorage.getItem('businessName')
  const userEmail = localStorage.getItem('email')

  useEffect(() => {
    apiClient.getVatSummary(egsUnitId)
      .then((res) => setVat(res.data))
      .catch(() => setVat(null))

    apiClient.getPlan(egsUnitId)
      .then((res) => setPlan(res.data))
      .catch(() => setPlan(null))
  }, [egsUnitId])

  function handleLanguageChange(code: string) {
    i18n.changeLanguage(code)
    localStorage.setItem('lang', code)
  }

  function handleLogout() {
    if (!window.confirm(t('auth.logoutConfirm', { defaultValue: 'Sign out of Pocket Fatoora?' }))) {
      return
    }
    localStorage.removeItem('token')
    localStorage.removeItem('egsUnitId')
    localStorage.removeItem('businessName')
    localStorage.removeItem('email')
    localStorage.removeItem('selectedPlan')
    window.location.href = '/welcome'
  }

  const isFree = plan?.planType === 'FREE'
  const nearLimit =
    isFree && plan !== null && plan.monthlyInvoiceCount / plan.monthlyLimit >= 0.8
  const limitReached = isFree && plan !== null && plan.monthlyInvoiceCount >= plan.monthlyLimit
  const remaining = isFree && plan ? Math.max(0, plan.monthlyLimit - plan.monthlyInvoiceCount) : 0

  return (
    <div className="space-y-5">
      <div className="bg-gradient-to-br from-slate-950 via-slate-900 to-emerald-950 text-white px-6 pt-6 pb-8 rounded-b-[2rem] shadow-lg">
        <div className="flex items-center justify-between gap-2 mb-5">
          <button
            type="button"
            onClick={() => navigate('/onboard')}
            className="inline-flex items-center gap-1.5 bg-emerald-500/20 hover:bg-emerald-500/30 border border-emerald-400/35 text-emerald-200 text-[11px] font-semibold px-3 py-1 rounded-full transition"
          >
            <ShieldCheck className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
            <span className="truncate">
              {savedEgsId
                ? t('home.egsActiveBadge', { id: egsUnitId })
                : t('home.setupEgsBadge')}
            </span>
            <ChevronRight className="w-3 h-3 opacity-80 shrink-0 rtl-flip" />
          </button>

          <div className="flex items-center gap-1.5 shrink-0">
            <div
              dir="ltr"
              className="inline-flex rounded-xl bg-white/10 p-0.5 border border-white/10"
              role="group"
              aria-label="Language switcher"
            >
              {languages.map((lang) => {
                const isActive = i18n.language === lang.code
                return (
                  <button
                    key={lang.code}
                    type="button"
                    onClick={() => handleLanguageChange(lang.code)}
                    className={`px-2 py-1 rounded-lg text-[11px] font-semibold transition ${
                      isActive
                        ? 'bg-white text-slate-900 shadow-sm'
                        : 'text-slate-300 hover:text-white'
                    }`}
                  >
                    {lang.label}
                  </button>
                )
              })}
            </div>

            <button
              type="button"
              onClick={handleLogout}
              className="w-8 h-8 rounded-xl bg-white/10 hover:bg-red-500/20 border border-white/10 text-slate-200 hover:text-red-300 flex items-center justify-center transition"
              aria-label={t('auth.logout', { defaultValue: 'Sign Out' })}
              title={t('auth.logout', { defaultValue: 'Sign Out' })}
            >
              <LogOut className="w-3.5 h-3.5 rtl-flip" />
            </button>
          </div>
        </div>

        <div>
          <h1 className="text-2xl font-bold tracking-tight">{t('app.title')}</h1>
          <p className="text-xs text-slate-300 mt-0.5 truncate">
            {businessName || userEmail || t('app.subtitle')}
          </p>
        </div>

        <button
          type="button"
          onClick={() => navigate('/vat')}
          className="mt-5 w-full bg-white/[0.08] hover:bg-white/[0.12] border border-white/15 backdrop-blur-md rounded-2xl p-4 text-start transition flex items-center justify-between gap-3"
        >
          <div>
            <div className="text-[11px] uppercase tracking-wider text-emerald-300/90 font-semibold">
              {t('vat.netPayable')}
            </div>
            <div className="text-2xl font-extrabold text-white mt-1 tracking-tight">
              {vat ? vat.netZatcaPayableSar.toFixed(2) : '0.00'}{' '}
              <span className="text-xs font-semibold text-emerald-400">{t('vat.sar')}</span>
            </div>
          </div>
          <div className="w-11 h-11 rounded-2xl bg-emerald-500/20 border border-emerald-400/25 text-emerald-300 flex items-center justify-center shrink-0">
            <Landmark className="w-5 h-5" />
          </div>
        </button>
      </div>

      <div className="px-5 space-y-3.5">
        {nearLimit && plan && (
          <button
            type="button"
            onClick={() => navigate('/plan')}
            className={`w-full rounded-2xl p-3.5 text-start flex items-center justify-between gap-2 border transition ${
              limitReached
                ? 'bg-red-50 border-red-200 text-red-900'
                : 'bg-amber-50 border-amber-200 text-amber-900'
            }`}
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <AlertTriangle
                className={`w-4 h-4 shrink-0 ${
                  limitReached ? 'text-red-600' : 'text-amber-600'
                }`}
              />
              <span className="text-xs font-semibold truncate">
                {limitReached
                  ? t('plan.limitReached')
                  : t('plan.remaining', { count: remaining })}
              </span>
            </div>
            <span className="text-[11px] font-bold underline shrink-0">
              {t('plan.upgradeAnnual')}
            </span>
          </button>
        )}

        <div className="grid grid-cols-2 gap-3.5">
          <button
            type="button"
            onClick={() => navigate('/invoice')}
            className="bg-white border border-slate-200/90 hover:border-emerald-300 rounded-2xl p-4 text-start shadow-sm hover:shadow-md active:scale-[0.98] transition-all flex flex-col justify-between min-h-[140px]"
          >
            <div className="w-11 h-11 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <FilePlus2 className="w-6 h-6" />
            </div>
            <div className="mt-3">
              <div className="text-sm font-bold text-slate-900">{t('home.issueInvoice')}</div>
              <div className="text-[11px] text-slate-500 mt-1 line-clamp-2 leading-snug">
                {t('home.issueInvoiceDesc')}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => navigate('/scan')}
            className="bg-white border border-slate-200/90 hover:border-blue-300 rounded-2xl p-4 text-start shadow-sm hover:shadow-md active:scale-[0.98] transition-all flex flex-col justify-between min-h-[140px]"
          >
            <div className="w-11 h-11 rounded-2xl bg-blue-50 text-blue-600 flex items-center justify-center">
              <QrCode className="w-6 h-6" />
            </div>
            <div className="mt-3">
              <div className="text-sm font-bold text-slate-900">{t('home.scanReceipt')}</div>
              <div className="text-[11px] text-slate-500 mt-1 line-clamp-2 leading-snug">
                {t('home.scanReceiptDesc')}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => navigate('/vat')}
            className="bg-white border border-slate-200/90 hover:border-slate-300 rounded-2xl p-4 text-start shadow-sm hover:shadow-md active:scale-[0.98] transition-all flex flex-col justify-between min-h-[140px]"
          >
            <div className="w-11 h-11 rounded-2xl bg-slate-100 text-slate-800 flex items-center justify-center">
              <PieChart className="w-6 h-6" />
            </div>
            <div className="mt-3">
              <div className="text-sm font-bold text-slate-900">{t('home.vatSummary')}</div>
              <div className="text-[11px] text-slate-500 mt-1 line-clamp-2 leading-snug">
                {t('home.vatSummaryDesc')}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => navigate('/plan')}
            className="bg-white border border-slate-200/90 hover:border-amber-300 rounded-2xl p-4 text-start shadow-sm hover:shadow-md active:scale-[0.98] transition-all flex flex-col justify-between min-h-[140px]"
          >
            <div className="flex items-center justify-between w-full">
              <div className="w-11 h-11 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center">
                <Crown className="w-6 h-6" />
              </div>
              {plan && (
                <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-slate-100 text-slate-700 border border-slate-200">
                  {plan.planType}
                </span>
              )}
            </div>
            <div className="mt-3">
              <div className="text-sm font-bold text-slate-900">{t('plan.title')}</div>
              <div className="text-[11px] text-slate-500 mt-1 line-clamp-2 leading-snug">
                {plan?.planType === 'FREE'
                  ? `${plan.monthlyInvoiceCount}/${plan.monthlyLimit} · ${t('plan.free')}`
                  : t('plan.subtitle')}
              </div>
            </div>
          </button>
        </div>

        <button
          type="button"
          onClick={() => navigate('/onboard')}
          className="w-full bg-emerald-50/70 border border-emerald-200/80 hover:border-emerald-300 rounded-2xl p-4 text-start shadow-sm active:scale-[0.99] transition-all flex items-center justify-between gap-3"
        >
          <div className="flex items-center gap-3.5 min-w-0">
            <div className="w-11 h-11 rounded-2xl bg-emerald-100 text-emerald-700 flex items-center justify-center shrink-0">
              <Building2 className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <div className="text-sm font-bold text-slate-900">{t('home.egsTitle')}</div>
              <div className="text-xs text-slate-600 mt-0.5 truncate">
                {savedEgsId
                  ? t('home.egsConnectedDesc', { id: egsUnitId })
                  : t('home.egsUnregisteredDesc')}
              </div>
            </div>
          </div>
          <ChevronRight className="w-5 h-5 text-emerald-600 shrink-0 rtl-flip" />
        </button>
      </div>
    </div>
  )
}