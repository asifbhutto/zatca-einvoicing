import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Building2, CheckCircle2, ArrowLeft, Crown } from 'lucide-react'
import { apiClient, type EgsUnit } from '../config/api'

export default function Onboard() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [form, setForm] = useState({
    businessName: '',
    vatNumber: '',
    crn: '',
    branchName: t('onboard.defaultBranch'),
    otp: '',
    streetName: '',
    buildingNumber: '',
    district: '',
    city: t('onboard.defaultCity'),
    postalCode: ''
  })

  const [loading, setLoading] = useState(false)
  const [stepStatus, setStepStatus] = useState<string | null>(null)
  const [activatedUnit, setActivatedUnit] = useState<EgsUnit | null>(null)
  const [autoUpgraded, setAutoUpgraded] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function updateField(key: keyof typeof form, value: string) {
    setForm((prev) => ({ ...prev, [key]: value }))
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true)
    setError(null)
    try {
      setStepStatus(t('onboard.stepRegistering'))
      const onboardRes = await apiClient.onboard(form)
      const created = onboardRes.data

      setStepStatus(t('onboard.stepActivating'))
      const activateRes = await apiClient.activate(created.id)
      const active = activateRes.data

      localStorage.setItem('egsUnitId', String(active.id))
      localStorage.setItem('businessName', active.businessName)

      if (localStorage.getItem('selectedPlan') === 'ANNUAL') {
        setStepStatus(t('plan.upgrading'))
        try {
          await apiClient.upgradePlan(active.id, 'ANNUAL')
          setAutoUpgraded(true)
        } catch {
          // Non-fatal: EGS activation succeeded, upgrade can be retried from /plan
          navigate('/plan')
          return
        }
      }
      localStorage.removeItem('selectedPlan')

      setActivatedUnit(active)
    } catch (err: unknown) {
      const apiMsg =
        typeof err === 'object' &&
        err !== null &&
        'response' in err &&
        typeof (err as { response?: { data?: { message?: string } } }).response?.data?.message === 'string'
          ? (err as { response: { data: { message: string } } }).response.data.message
          : null
      setError(apiMsg || (err instanceof Error ? err.message : t('onboard.failed')))
    } finally {
      setLoading(false)
      setStepStatus(null)
    }
  }

  if (activatedUnit) {
    return (
      <div className="p-6 space-y-4">
        <div className="bg-white border border-slate-200/90 rounded-3xl p-6 shadow-lg text-center">
          <div className="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto mb-3">
            <CheckCircle2 className="w-7 h-7" />
          </div>
          <h2 className="text-lg font-bold text-slate-900">{t('onboard.activatedTitle')}</h2>
          <p className="text-xs text-slate-500 mt-0.5">{activatedUnit.businessName}</p>

          {autoUpgraded && (
            <div className="mt-3 inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-bold bg-amber-50 text-amber-800 border border-amber-200">
              <Crown className="w-3.5 h-3.5" />
              <span>{t('plan.annual')}</span>
            </div>
          )}

          <div className="border-t border-dashed border-slate-200 pt-4 mt-5 space-y-2.5 text-sm text-start">
            <div className="flex justify-between">
              <span className="text-slate-500">{t('onboard.egsUnitId')}</span>
              <span className="font-bold text-emerald-600">#{activatedUnit.id}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('onboard.vatLabel')}</span>
              <span dir="ltr" className="font-mono text-xs text-slate-700">
                {activatedUnit.vatNumber}
              </span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('onboard.branchLabel')}</span>
              <span className="font-medium text-slate-800">{activatedUnit.branchName}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('onboard.deviceUuid')}</span>
              <span dir="ltr" className="font-mono text-[11px] text-slate-500 truncate max-w-[160px]">
                {activatedUnit.deviceUuid}
              </span>
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={() => navigate('/')}
          className="w-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white rounded-2xl py-4 font-semibold shadow-lg shadow-emerald-600/20 active:scale-[0.98] transition"
        >
          {t('onboard.goToDashboard')}
        </button>
      </div>
    )
  }

  return (
    <div className="p-6 space-y-5">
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
            <h2 className="text-lg font-bold text-slate-900">{t('onboard.title')}</h2>
            <p className="text-xs text-slate-500">{t('onboard.subtitle')}</p>
          </div>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="space-y-4">
        <div className="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-sm space-y-3">
          <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-slate-400">
            <Building2 className="w-3.5 h-3.5" />
            <span>{t('onboard.businessIdentity')}</span>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">
              {t('onboard.businessName')}
            </label>
            <input
              value={form.businessName}
              onChange={(e) => updateField('businessName', e.target.value)}
              required
              placeholder={t('onboard.businessNamePlaceholder')}
              className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.vatNumber')}
              </label>
              <input
                dir="ltr"
                value={form.vatNumber}
                onChange={(e) => updateField('vatNumber', e.target.value)}
                required
                maxLength={15}
                placeholder="310122393500003"
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.crn')}
              </label>
              <input
                dir="ltr"
                value={form.crn}
                onChange={(e) => updateField('crn', e.target.value)}
                required
                maxLength={10}
                placeholder="1010456789"
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.branchName')}
              </label>
              <input
                value={form.branchName}
                onChange={(e) => updateField('branchName', e.target.value)}
                required
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.otp')}
              </label>
              <input
                dir="ltr"
                value={form.otp}
                onChange={(e) => updateField('otp', e.target.value)}
                required
                maxLength={6}
                placeholder={t('onboard.otpPlaceholder')}
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>
          </div>
        </div>

        <div className="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-sm space-y-3">
          <div className="text-xs font-bold uppercase tracking-wider text-slate-400">
            {t('onboard.nationalAddress')}
          </div>

          <div className="grid grid-cols-3 gap-3">
            <div className="col-span-2">
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.streetName')}
              </label>
              <input
                value={form.streetName}
                onChange={(e) => updateField('streetName', e.target.value)}
                required
                placeholder={t('onboard.streetPlaceholder')}
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.buildingNumber')}
              </label>
              <input
                dir="ltr"
                value={form.buildingNumber}
                onChange={(e) => updateField('buildingNumber', e.target.value)}
                required
                maxLength={4}
                placeholder="4321"
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.district')}
              </label>
              <input
                value={form.district}
                onChange={(e) => updateField('district', e.target.value)}
                required
                placeholder={t('onboard.districtPlaceholder')}
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">
                {t('onboard.city')}
              </label>
              <input
                value={form.city}
                onChange={(e) => updateField('city', e.target.value)}
                required
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">
              {t('onboard.postalCode')}
            </label>
            <input
              dir="ltr"
              value={form.postalCode}
              onChange={(e) => updateField('postalCode', e.target.value)}
              required
              maxLength={5}
              placeholder="12214"
              className="w-full bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white"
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
          className="w-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white rounded-2xl py-4 font-semibold shadow-lg shadow-emerald-600/20 disabled:opacity-60 active:scale-[0.98] transition"
        >
          {loading ? (stepStatus || t('onboard.activating')) : t('onboard.submit')}
        </button>
      </form>
    </div>
  )
}