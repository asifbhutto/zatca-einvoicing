import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import {
  QrCode,
  CheckCircle2,
  ShieldCheck,
  AlertTriangle,
  RotateCcw,
  Save,
  Store,
  Hash
} from 'lucide-react'
import { apiClient, type SupplierReceipt } from '../config/api'
import QrScanner from '../components/QrScanner'

interface DecodedQr {
  sellerName: string
  vatNumber: string
  isValidSaudiVat: boolean
  timestamp: string
  invoiceTotalWithVat: string
  vatAmount: string
  invoiceHash: string
  signature: string
  publicKey: string
  certificateSignature: string
  phase2Complete: boolean
}

export default function ScanReceipt() {
  const { t } = useTranslation()
  const [qrBase64, setQrBase64] = useState<string | null>(null)
  const [decoded, setDecoded] = useState<DecodedQr | null>(null)
  const [saved, setSaved] = useState<SupplierReceipt | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const egsUnitId = Number(localStorage.getItem('egsUnitId') || '1')

  async function handleScan(result: string) {
    setQrBase64(result)
    setError(null)
    setLoading(true)
    try {
      const res = await apiClient.decodeQr(result)
      setDecoded(res.data as DecodedQr)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : t('scan.decodeError'))
    } finally {
      setLoading(false)
    }
  }

  async function handleSave() {
    if (!qrBase64) return
    setLoading(true)
    setError(null)
    try {
      const res = await apiClient.saveReceipt({
        egsUnitId,
        qrBase64,
        receiptImageUrl: null
      })
      setSaved(res.data)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : t('scan.saveError'))
    } finally {
      setLoading(false)
    }
  }

  function reset() {
    setQrBase64(null)
    setDecoded(null)
    setSaved(null)
    setError(null)
  }

  if (saved) {
    return (
      <div className="p-6 space-y-4">
        <div className="bg-white border border-slate-200/90 rounded-3xl p-6 shadow-lg text-center">
          <div className="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto mb-3">
            <CheckCircle2 className="w-7 h-7" />
          </div>
          <h2 className="text-lg font-bold text-slate-900">{t('scan.saved')}</h2>
          <p className="text-xs text-slate-400 mt-0.5">{saved.sellerName}</p>

          <div className="border-t border-dashed border-slate-200 pt-4 mt-5 space-y-2.5 text-sm text-start">
            <div className="flex justify-between">
              <span className="text-slate-500">{t('scan.sellerName')}</span>
              <span className="font-semibold text-slate-800">{saved.sellerName}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('scan.vatNumber')}</span>
              <span dir="ltr" className="font-mono text-xs text-slate-700">
                {saved.sellerVatNumber}
              </span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">{t('scan.vatAmount')}</span>
              <span className="font-medium text-blue-600">
                {saved.vatAmount} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between text-base pt-2 border-t border-slate-100">
              <span className="font-bold text-slate-900">{t('scan.totalWithVat')}</span>
              <span className="font-bold text-emerald-600">
                {saved.totalWithVat} {t('vat.sar')}
              </span>
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={reset}
          className="w-full bg-slate-900 hover:bg-slate-800 text-white rounded-2xl py-4 font-semibold shadow-md flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <RotateCcw className="w-5 h-5" />
          <span>{t('scan.scanAgain')}</span>
        </button>
      </div>
    )
  }

  if (decoded) {
    return (
      <div className="p-6 space-y-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-blue-100 text-blue-700 flex items-center justify-center">
            <QrCode className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-xl font-bold text-slate-900">{t('scan.decoded')}</h2>
            <p className="text-xs text-slate-500">{decoded.timestamp}</p>
          </div>
        </div>

        <div className="bg-white border border-slate-200/90 rounded-3xl p-5 shadow-sm space-y-4">
          <div className="flex items-start justify-between gap-3 pb-3 border-b border-slate-100">
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-slate-100 text-slate-700 flex items-center justify-center shrink-0">
                <Store className="w-5 h-5" />
              </div>
              <div>
                <div className="text-sm font-bold text-slate-900">{decoded.sellerName}</div>
                <div dir="ltr" className="text-xs font-mono text-slate-500 flex items-center gap-1 mt-0.5">
                  <Hash className="w-3 h-3" />
                  <span>{decoded.vatNumber}</span>
                </div>
              </div>
            </div>

            {decoded.phase2Complete ? (
              <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200 shrink-0">
                <ShieldCheck className="w-3.5 h-3.5" />
                <span>{t('scan.phase2')}</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-700 border border-amber-200 shrink-0">
                <AlertTriangle className="w-3.5 h-3.5" />
                <span>{t('scan.phase1')}</span>
              </span>
            )}
          </div>

          <div className="space-y-2.5 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-500">{t('scan.vatAmount')}</span>
              <span className="font-semibold text-blue-600">
                {decoded.vatAmount} {t('vat.sar')}
              </span>
            </div>
            <div className="flex justify-between text-base pt-2 border-t border-slate-100">
              <span className="font-bold text-slate-900">{t('scan.totalWithVat')}</span>
              <span className="font-bold text-slate-900">
                {decoded.invoiceTotalWithVat} {t('vat.sar')}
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
          onClick={handleSave}
          disabled={loading}
          className="w-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white rounded-2xl py-4 font-semibold shadow-lg shadow-emerald-600/20 disabled:opacity-50 flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <Save className="w-5 h-5" />
          <span>{loading ? t('scan.saving') : t('scan.save')}</span>
        </button>

        <button
          type="button"
          onClick={reset}
          className="w-full bg-white border border-slate-200 text-slate-700 rounded-2xl py-3.5 font-semibold flex items-center justify-center gap-2 active:scale-[0.98] transition"
        >
          <RotateCcw className="w-4 h-4" />
          <span>{t('scan.scanAgain')}</span>
        </button>
      </div>
    )
  }

  return (
    <div className="p-6 space-y-5">
      <div className="flex items-center gap-3">
        <div className="w-10 h-10 rounded-xl bg-blue-100 text-blue-700 flex items-center justify-center">
          <QrCode className="w-5 h-5" />
        </div>
        <div>
          <h2 className="text-xl font-bold text-slate-900">{t('scan.title')}</h2>
          <p className="text-xs text-slate-500">{t('scan.cameraHint')}</p>
        </div>
      </div>

      <div className="bg-slate-950 p-3 rounded-3xl shadow-xl relative">
        <div className="relative rounded-2xl overflow-hidden">
          <QrScanner onScan={handleScan} paused={loading} />

          <div className="pointer-events-none absolute inset-6">
            <div className="absolute top-0 left-0 w-7 h-7 border-t-4 border-l-4 border-emerald-400 rounded-tl-xl" />
            <div className="absolute top-0 right-0 w-7 h-7 border-t-4 border-r-4 border-emerald-400 rounded-tr-xl" />
            <div className="absolute bottom-0 left-0 w-7 h-7 border-b-4 border-l-4 border-emerald-400 rounded-bl-xl" />
            <div className="absolute bottom-0 right-0 w-7 h-7 border-b-4 border-r-4 border-emerald-400 rounded-br-xl" />
          </div>
        </div>

        <div className="text-center text-xs text-slate-300 py-2.5 font-medium">
          {loading ? t('scan.scanning') : t('scan.alignFrame')}
        </div>
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 text-xs rounded-xl p-3">
          {error}
        </div>
      )}
    </div>
  )
}