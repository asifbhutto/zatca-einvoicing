import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { ArrowLeft, CheckCircle2, Crown, ShieldCheck, Clock, FileCheck2 } from 'lucide-react'
import { apiClient, type PlanStatus } from '../config/api'

export default function Plan() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [plan, setPlan] = useState<PlanStatus | null>(null)
  const [loading, setLoading] = useState(true)
  const [upgrading, setUpgrading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const egsUnitId = Number(localStorage.getItem('egsUnitId') || '1')

  async function loadPlan() {
    setLoading(true)
    setError(null)
    try {
      const res = await apiClient.getPlan(egsUnitId)
      setPlan(res.data)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : t('plan.loadError'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadPlan()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [egsUnitId])

  async function handleUpgrade(planType: string) {
    setUpgrading(true)
    setError(null)
    try {
      const res = await apiClient.upgradePlan(egsUnitId, planType)
      setPlan(res.data)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : t('plan.upgradeError'))
    } finally {
      setUpgrading(false)
    }
  }

  if (loading) {
    return (
      <div className="p-6 space-y-4 animate-pulse">
        <div className="h-7 w-40 bg-slate-200 rounded-lg" />
        <div className="h-36 bg-slate-200 rounded-3xl" />
        <div className="h-32 bg-slate-200 rounded-2xl" />
        <div className="h-40 bg-slate-200 rounded-2xl" />
      </div>
    )
  }

  if (!plan) {
    return (
      <div className="p-6">
        <div className="bg-red-50 border border-red-200 text-red-700 text-sm rounded-2xl p-4">
          {error || t('plan.loadError')}
        </div>
      </div>
    )
  }

  const isFree = plan.planType === 'FREE'
  const remaining = isFree ? Math.max(0, plan.monthlyLimit - plan.monthlyInvoiceCount) : -1
  const usagePercent = isFree
    ? Math.min(100, (plan.monthlyInvoiceCount / plan.monthlyLimit) * 100)
    : 0

  return (
    <div className="p-6 space-y-5">
      {/* Header */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => navigate('/')}
            className="w-9 h-9 rounded-xl bg-white border border-slate-200 text-slate-600 flex items-center justify-center hover:bg-slate-50"
          >
            <ArrowLeft className="w-4 h-4 rtl-flip" />
          </button>
          <div>
            <h2 className="text-lg font-bold text-slate-900">{t('plan.title')}</h2>
            <p className="text-xs text-slate-500">{t('plan.subtitle')}</p>
          </div>
        </div>

        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
          <ShieldCheck className="w-3.5 h-3.5" />
          <span>EGS #{egsUnitId}</span>
        </span>
      </div>

      {/* Current Plan Card */}
      <div className="bg-gradient-to-br from-slate-950 via-slate-900 to-emerald-950 text-white rounded-3xl p-6 shadow-xl border border-emerald-500/20">
        <div className="flex items-center justify-between">
          <span className="text-[11px] uppercase tracking-wider text-emerald-300 font-semibold">
            {t('plan.currentPlan')}
          </span>
          <div className="w-10 h-10 rounded-xl bg-emerald-500/20 border border-emerald-400/30 flex items-center justify-center">
            <Crown className="w-5 h-5 text-emerald-300" />
          </div>
        </div>
        <div className="text-2xl font-extrabold mt-3 tracking-tight">
          {plan.planType === 'ANNUAL' && t('plan.annual')}
          {plan.planType === 'PILOT' && t('plan.pilot')}
          {plan.planType === 'FREE' && t('plan.free')}
        </div>
        {plan.planExpiryDate && (
          <div className="flex items-center gap-1.5 text-xs text-slate-300 mt-2.5">
            <Clock className="w-3.5 h-3.5 text-emerald-400" />
            <span>{t('plan.expires', { date: plan.planExpiryDate })}</span>
          </div>
        )}
      </div>

      {/* Quota Card */}
      <div className="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-sm space-y-3">
        <div className="flex items-center justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 flex items-center gap-1.5">
            <FileCheck2 className="w-3.5 h-3.5 text-emerald-600" />
            <span>{t('plan.monthlyUsage')}</span>
          </span>
          <span className="text-xs text-slate-400">
            {plan.quotaResetDate ? t('plan.resets', { date: plan.quotaResetDate }) : ''}
          </span>
        </div>

        {isFree ? (
          <>
            <div className="flex items-baseline gap-1.5">
              <span className="text-3xl font-extrabold text-slate-900">
                {plan.monthlyInvoiceCount}
              </span>
              <span className="text-sm text-slate-500">/ {plan.monthlyLimit}</span>
            </div>
            <div className="w-full h-2.5 bg-slate-100 rounded-full overflow-hidden">
              <div
                className={`h-full rounded-full transition-all ${
                  remaining === 0 ? 'bg-red-500' : 'bg-emerald-600'
                }`}
                style={{ width: `${usagePercent}%` }}
              />
            </div>
            <div className="text-xs text-slate-500">
              {remaining === 0
                ? t('plan.limitReached')
                : t('plan.remaining', { count: remaining })}
            </div>
          </>
        ) : (
          <div className="text-3xl font-extrabold text-emerald-600">
            ∞ <span className="text-sm font-medium text-slate-500">{t('plan.unlimited')}</span>
          </div>
        )}
      </div>

      {/* Error */}
      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 text-xs rounded-xl p-3">
          {error}
        </div>
      )}

      {/* Upgrade Section (FREE only) */}
      {isFree && (
        <div className="bg-emerald-50/80 border border-emerald-200 rounded-2xl p-5 space-y-3">
          <div className="flex items-center gap-2 text-emerald-900 font-bold text-sm">
            <ShieldCheck className="w-4 h-4 text-emerald-700" />
            <span>{t('plan.upgradeTitle')}</span>
          </div>
          <p className="text-xs text-slate-600 leading-relaxed">
            {t('plan.upgradeDesc')}
          </p>
          <button
            type="button"
            onClick={() => handleUpgrade('ANNUAL')}
            disabled={upgrading}
            className="w-full bg-gradient-to-r from-emerald-700 to-teal-600 hover:from-emerald-800 hover:to-teal-700 text-white rounded-xl py-3.5 font-semibold shadow-md shadow-emerald-700/20 disabled:opacity-60 active:scale-[0.98] transition flex items-center justify-center gap-2"
          >
            <CheckCircle2 className="w-4 h-4" />
            <span>{upgrading ? t('plan.upgrading') : t('plan.upgradeAnnual')}</span>
          </button>
          <p className="text-[11px] text-slate-500 text-center">
            {t('plan.paymentNote')}
          </p>
        </div>
      )}

      {/* Annual/Pilot Summary */}
      {!isFree && (
        <div className="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-sm space-y-2.5 text-sm">
          <div className="flex items-center justify-between">
            <span className="text-slate-500">{t('plan.status')}</span>
            <span className="inline-flex items-center gap-1 text-emerald-700 font-semibold">
              <CheckCircle2 className="w-4 h-4" />
              {t('plan.active')}
            </span>
          </div>
          <div className="flex items-center justify-between pt-2 border-t border-slate-100">
            <span className="text-slate-500">{t('plan.totalInvoices')}</span>
            <span className="font-semibold text-slate-800">{plan.monthlyInvoiceCount}</span>
          </div>
        </div>
      )}
    </div>
  )
}
