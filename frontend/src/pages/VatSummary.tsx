import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import {
  ArrowDownLeft,
  ArrowUpRight,
  Landmark,
  Receipt,
  ShieldCheck,
  AlertTriangle,
  QrCode
} from 'lucide-react'
import {
  apiClient,
  type VatSummary as VatSummaryType,
  type SupplierReceipt
} from '../config/api'

export default function VatSummary() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const [summary, setSummary] = useState<VatSummaryType | null>(null)
  const [receipts, setReceipts] = useState<SupplierReceipt[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const egsUnitId = Number(localStorage.getItem('egsUnitId') || '1')

  useEffect(() => {
    Promise.all([
      apiClient.getVatSummary(egsUnitId),
      apiClient.listReceipts(egsUnitId)
    ])
      .then(([summaryRes, receiptsRes]) => {
        setSummary(summaryRes.data)
        setReceipts(receiptsRes.data)
      })
      .catch((err) => setError(err instanceof Error ? err.message : t('vat.loadError')))
      .finally(() => setLoading(false))
  }, [egsUnitId, t])

  if (loading) {
    return (
      <div className="p-6 space-y-4 animate-pulse">
        <div className="h-7 w-40 bg-slate-200 rounded-lg" />
        <div className="h-32 bg-slate-200 rounded-3xl" />
        <div className="h-24 bg-slate-200 rounded-2xl" />
        <div className="h-24 bg-slate-200 rounded-2xl" />
        <div className="h-40 bg-slate-200 rounded-2xl" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="p-6">
        <div className="bg-red-50 border border-red-200 text-red-700 text-sm rounded-2xl p-4">
          {error}
        </div>
      </div>
    )
  }

  if (!summary) return null

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold text-slate-900">{t('vat.title')}</h2>

      {/* Primary Net Payable Card */}
      <div className="bg-gradient-to-br from-slate-900 via-slate-800 to-emerald-950 text-white rounded-3xl p-6 shadow-xl">
        <div className="flex items-center justify-between">
          <span className="text-xs uppercase tracking-wider text-slate-300 font-medium">
            {t('vat.netPayable')}
          </span>
          <div className="w-9 h-9 rounded-xl bg-white/10 flex items-center justify-center">
            <Landmark className="w-5 h-5 text-emerald-400" />
          </div>
        </div>
        <div className="text-3xl font-extrabold mt-3 tracking-tight">
          {summary.netZatcaPayableSar.toFixed(2)}{' '}
          <span className="text-base font-medium text-emerald-400">{t('vat.sar')}</span>
        </div>
      </div>

      {/* Output vs Input VAT Breakdown */}
      <div className="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-sm flex items-center justify-between">
        <div>
          <div className="text-xs font-medium text-slate-500">{t('vat.collected')}</div>
          <div className="text-xl font-bold text-emerald-600 mt-1">
            {summary.collectedOutputVatSar.toFixed(2)} {t('vat.sar')}
          </div>
        </div>
        <div className="w-11 h-11 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
          <ArrowDownLeft className="w-5 h-5" />
        </div>
      </div>

      <div className="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-sm flex items-center justify-between">
        <div>
          <div className="text-xs font-medium text-slate-500">{t('vat.deductible')}</div>
          <div className="text-xl font-bold text-blue-600 mt-1">
            {summary.deductibleInputVatSar.toFixed(2)} {t('vat.sar')}
          </div>
        </div>
        <div className="w-11 h-11 rounded-2xl bg-blue-50 text-blue-600 flex items-center justify-center">
          <ArrowUpRight className="w-5 h-5" />
        </div>
      </div>

      {/* Scanned Supplier Receipts History */}
      <div className="pt-2 space-y-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Receipt className="w-4 h-4 text-slate-500" />
            <h3 className="text-sm font-bold text-slate-800">
              {t('vat.receiptsCount', { count: receipts.length })}
            </h3>
          </div>
          <button
            type="button"
            onClick={() => navigate('/scan')}
            className="text-xs font-semibold text-blue-600 hover:text-blue-700"
          >
            {t('vat.scanNew')}
          </button>
        </div>

        {receipts.length === 0 ? (
          <div className="bg-white border border-dashed border-slate-300 rounded-2xl p-6 text-center space-y-2">
            <div className="w-10 h-10 rounded-xl bg-slate-100 text-slate-400 flex items-center justify-center mx-auto">
              <QrCode className="w-5 h-5" />
            </div>
            <div className="text-sm font-semibold text-slate-700">
              {t('vat.noReceiptsTitle')}
            </div>
            <p className="text-xs text-slate-500">
              {t('vat.noReceiptsDesc')}
            </p>
          </div>
        ) : (
          <div className="space-y-2.5">
            {receipts.map((receipt) => {
              const formattedDate = receipt.scannedAt
                ? new Date(receipt.scannedAt).toLocaleDateString(i18n.language, {
                    year: 'numeric',
                    month: 'short',
                    day: 'numeric'
                  })
                : ''

              return (
                <div
                  key={receipt.id}
                  className="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-sm flex items-center justify-between gap-3"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1.5">
                      <span className="text-sm font-bold text-slate-900 truncate">
                        {receipt.sellerName || t('vat.unknownSeller')}
                      </span>
                      {receipt.validSaudiVat ? (
                        <ShieldCheck
                          className="w-4 h-4 text-emerald-600 shrink-0"
                          aria-label="Valid Saudi VAT"
                        />
                      ) : (
                        <AlertTriangle
                          className="w-4 h-4 text-amber-500 shrink-0"
                          aria-label="Unverified VAT"
                        />
                      )}
                    </div>

                    <div
                      dir="ltr"
                      className="text-[11px] font-mono text-slate-400 mt-0.5 truncate"
                    >
                      {t('vat.vatPrefix')} {receipt.sellerVatNumber || '-'}
                      {formattedDate ? ` · ${formattedDate}` : ''}
                    </div>
                  </div>

                  <div className="text-end shrink-0">
                    <div className="text-sm font-bold text-blue-600">
                      +{Number(receipt.vatAmount || 0).toFixed(2)} {t('vat.sar')}
                    </div>
                    <div className="text-[11px] text-slate-400 mt-0.5">
                      {t('vat.totalPrefix')} {Number(receipt.totalWithVat || 0).toFixed(2)}
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>
    </div>
  )
}
