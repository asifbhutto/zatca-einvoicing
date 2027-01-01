import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import {
  CheckCircle2,
  Share2,
  PlusCircle,
  Receipt,
  Crown,
  AlertTriangle,
  ArrowRight
} from 'lucide-react'
import { QRCodeCanvas } from 'qrcode.react'
import { apiClient, type InvoiceRecord, type PlanStatus } from '../config/api'

export default function NewInvoice() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [itemName, setItemName] = useState('')
  const [quantity, setQuantity] = useState('1')
  const [unitPrice, setUnitPrice] = useState('')
  const [loading, setLoading] = useState(false)
  const [sharing, setSharing] = useState(false)
  const [invoice, setInvoice] = useState<InvoiceRecord | null>(null)
  const [plan, setPlan] = useState<PlanStatus | null>(null)
  const [error, setError] = useState<string | null>(null)

  const egsUnitId = Number(localStorage.getItem('egsUnitId') || '1')

  useEffect(() => {
    apiClient.getPlan(egsUnitId)
      .then((res) => setPlan(res.data))
      .catch(() => setPlan(null))
  }, [egsUnitId, invoice])

  const isFree = plan?.planType === 'FREE'
  const remaining =
    isFree && plan ? Math.max(0, plan.monthlyLimit - plan.monthlyInvoiceCount) : null
  const isLimitReached = isFree && remaining === 0
  const isNearLimit =
    isFree &&
    plan !== null &&
    remaining !== null &&
    remaining > 0 &&
    plan.monthlyInvoiceCount / plan.monthlyLimit >= 0.8

  const qtyNum = Math.max(0, Number(quantity) || 0)
  const priceNum = Math.max(0, Number(unitPrice) || 0)
  const subtotalPreview = qtyNum * priceNum
  const vatPreview = subtotalPreview * 0.15
  const totalPreview = subtotalPreview + vatPreview

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (isLimitReached) return
    setLoading(true)
    setError(null)
    try {
      const res = await apiClient.createInvoice({
        egsUnitId,
        itemName,
        quantity: Number(quantity),
        unitPriceExclVat: Number(unitPrice)
      })
      setInvoice(res.data)
    } catch (err: unknown) {
      const status =
        typeof err === 'object' && err !== null && 'response' in err
          ? (err as { response?: { status?: number } }).response?.status
          : undefined
      if (status === 402 || status === 403) {
        setPlan((prev) =>
          prev ? { ...prev, monthlyInvoiceCount: prev.monthlyLimit } : null
        )
      } else {
        setError(err instanceof Error ? err.message : t('invoice.issueError'))
      }
    } finally {
      setLoading(false)
    }
  }

  async function sharePdfViaWhatsApp() {
    if (!invoice || sharing) return
    setSharing(true)
    setError(null)
    try {
      const pdfRes = await apiClient.getInvoicePdf(invoice.id)
      const blob = new Blob([pdfRes.data], { type: 'application/pdf' })
      const file = new File([blob], `${invoice.invoiceNumber}.pdf`, { type: 'application/pdf' })

      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        try {
          await navigator.share({
            title: `Invoice ${invoice.invoiceNumber}`,
            files: [file]
          })
          return
        } catch (shareErr) {
          console.warn('Native share failed, falling back', shareErr)
        }
      }

      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `${invoice.invoiceNumber}.pdf`
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      setTimeout(() => URL.revokeObjectURL(url), 10000)

      const text =
        `Invoice ${invoice.invoiceNumber}\n` +
        `Item: ${invoice.itemName}\n` +
        `Total: ${invoice.totalAmount} ${t('vat.sar')}\n` +
        `VAT: ${invoice.vatAmount} ${t('vat.sar')}`
      window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, '_blank')
    } catch (err) {
      console.error('Failed to share PDF', err)
      setError(t('invoice.pdfError'))
    } finally {
      setSharing(false)
    }
  }

  if (invoice) {
    return (
      <div className="p-6 space-y-4">
        <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-lg text-center">
          <div className="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto mb-3">
            <CheckCircle2 className="w-7 h-7" />
          </div>
          <h2 className="text-lg font-bold text-slate-900">{t('invoice.success')}</h2>
          <p className="text-xs text-slate-400 mt-0.5">{invoice.invoiceNumber}</p>

          {invoice.qrCodeBase64 && (
            <div className="my-5 p-3 bg-white border border-slate-200/80 rounded-2xl inline-flex justify-center shadow-sm">
              <QRCodeCanvas
                value={invoice.qrCodeBase64}
                size={200}
                level="M"
                includeMargin={true}
              />
            </div>
          )}

          <div className="border-t border-dashed border-slate-200 pt-4 mt-2 space-y-2.5 text-sm text-start">
            <div className="flex justify-between">
              <span className="text-slate-500">{t('invoice.itemName')}</span>
              <span className="font-semibold text-slate-800">{invoice.itemName}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('invoice.vatLine')}</span>
              <span className="font-medium text-slate-700">
                {invoice.vatAmount} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between text-base pt-2 border-t border-slate-100">
              <span className="font-bold text-slate-900">{t('invoice.total')}</span>
              <span className="font-bold text-emerald-600">
                {invoice.totalAmount} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between items-center pt-1">
              <span className="text-slate-500">{t('invoice.status')}</span>
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                {invoice.zatcaStatus}
              </span>
            </div>
          </div>
        </div>

        {error && (
          <div className="bg-red-50 border border-red-200 text-red-700 text-xs rounded-xl p-3">
            {error}
          </div>
        )}

        <button
          type="button"
          onClick={sharePdfViaWhatsApp}
          disabled={sharing}
          className="w-full bg-green-600 hover:bg-green-700 text-white rounded-2xl py-4 font-semibold shadow-md shadow-green-600/20 flex items-center justify-center gap-2 disabled:opacity-60 active:scale-[0.98] transition"
        >
          <Share2 className="w-5 h-5" />
          <span>{sharing ? t('invoice.generatingPdf') : t('invoice.sendWhatsApp')}</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setInvoice(null)
            setItemName('')
            setQuantity('1')
            setUnitPrice('')
            setError(null)
          }}
          className="w-full bg-white border border-slate-200 text-slate-700 rounded-2xl py-4 font-semibold flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <PlusCircle className="w-5 h-5" />
          <span>{t('invoice.newInvoice')}</span>
        </button>
      </div>
    )
  }

  return (
    <div className="p-6 min-h-full flex flex-col">
      <div className="flex items-center gap-3 mb-5">
        <div className="w-10 h-10 rounded-xl bg-emerald-100 text-emerald-700 flex items-center justify-center shrink-0">
          <Receipt className="w-5 h-5" />
        </div>
        <div>
          <h2 className="text-xl font-bold text-slate-900">{t('home.issueInvoice')}</h2>
          <p className="text-xs text-slate-500">{t('home.issueInvoiceDesc')}</p>
        </div>
      </div>

      {isNearLimit && (
        <button
          type="button"
          onClick={() => navigate('/plan')}
          className="mb-4 w-full bg-amber-50 border border-amber-200 rounded-2xl p-3.5 text-start flex items-center justify-between gap-2 transition hover:bg-amber-100/70"
        >
          <div className="flex items-center gap-2.5">
            <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0" />
            <span className="text-xs font-semibold text-amber-900">
              {t('plan.remaining', { count: remaining })}
            </span>
          </div>
          <span className="text-[11px] font-bold text-amber-700 shrink-0">
            {t('plan.upgradeAnnual')}
          </span>
        </button>
      )}

      <form onSubmit={handleSubmit} className="flex-1 flex flex-col justify-between gap-5">
        <div className="space-y-4">
          <div className="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-sm space-y-4">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                {t('invoice.itemName')}
              </label>
              <input
                value={itemName}
                onChange={(e) => setItemName(e.target.value)}
                required
                disabled={isLimitReached}
                className="w-full bg-slate-50 border border-slate-200 rounded-xl px-4 py-3 text-base focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white transition disabled:opacity-60"
                placeholder={t('invoice.itemPlaceholder')}
              />
            </div>

            <div className="grid grid-cols-2 gap-3 items-end">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                  {t('invoice.quantity')}
                </label>
                <input
                  value={quantity}
                  onChange={(e) => setQuantity(e.target.value)}
                  required
                  disabled={isLimitReached}
                  type="number"
                  min="1"
                  step="1"
                  className="w-full bg-slate-50 border border-slate-200 rounded-xl px-4 py-3 text-base focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white transition disabled:opacity-60"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                  {t('invoice.unitPrice')}
                </label>
                <input
                  value={unitPrice}
                  onChange={(e) => setUnitPrice(e.target.value)}
                  required
                  disabled={isLimitReached}
                  type="number"
                  min="0"
                  step="0.01"
                  className="w-full bg-slate-50 border border-slate-200 rounded-xl px-4 py-3 text-base focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:bg-white transition disabled:opacity-60"
                  placeholder="100.00"
                />
              </div>
            </div>
          </div>

          <div className="bg-slate-900 text-white rounded-2xl p-5 shadow-md space-y-2 text-sm">
            <div className="flex justify-between text-slate-400">
              <span>{t('invoice.subtotal')}</span>
              <span>
                {subtotalPreview.toFixed(2)} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between text-slate-400">
              <span>{t('invoice.vatLine')}</span>
              <span>
                {vatPreview.toFixed(2)} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between text-base font-bold pt-2 border-t border-slate-800 text-emerald-400">
              <span>{t('invoice.total')}</span>
              <span>
                {totalPreview.toFixed(2)} {t('vat.sar')}
              </span>
            </div>
          </div>

          {error && (
            <div className="bg-red-50 border border-red-200 text-red-700 text-xs rounded-xl p-3">
              {error}
            </div>
          )}
        </div>

        {isLimitReached ? (
          <div className="bg-gradient-to-br from-emerald-950 to-slate-900 text-white border border-emerald-500/30 rounded-2xl p-5 space-y-3">
            <div className="flex items-center gap-2 text-amber-300 text-xs font-bold uppercase tracking-wider">
              <Crown className="w-4 h-4" />
              <span>{t('plan.limitReached')}</span>
            </div>
            <p className="text-xs text-slate-300 leading-relaxed">
              {t('plan.upgradeDesc')}
            </p>
            <button
              type="button"
              onClick={() => navigate('/plan')}
              className="w-full bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 text-slate-950 rounded-xl py-3.5 text-sm font-bold flex items-center justify-center gap-2 active:scale-[0.98] transition"
            >
              <span>{t('plan.upgradeAnnual')}</span>
              <ArrowRight className="w-4 h-4 rtl-flip" />
            </button>
          </div>
        ) : (
          <button
            type="submit"
            disabled={loading}
            className="w-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white rounded-2xl py-4 font-semibold shadow-lg shadow-emerald-600/20 disabled:opacity-50 active:scale-[0.98] transition"
          >
            {loading ? t('invoice.submitting') : t('invoice.submit')}
          </button>
        )}
      </form>
    </div>
  )
}