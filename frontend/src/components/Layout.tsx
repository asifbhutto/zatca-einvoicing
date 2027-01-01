import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate, useLocation } from 'react-router-dom'
import { Home, FilePlus2, QrCode, PieChart, Building2 } from 'lucide-react'

const tabs = [
  { key: 'home', path: '/', Icon: Home, fallback: 'Home' },
  { key: 'invoice', path: '/invoice', Icon: FilePlus2, fallback: 'Invoice' },
  { key: 'scan', path: '/scan', Icon: QrCode, fallback: 'Scan' },
  { key: 'vat', path: '/vat', Icon: PieChart, fallback: 'VAT' },
  { key: 'onboard', path: '/onboard', Icon: Building2, fallback: 'EGS' }
]

export default function Layout({ children }: { children: ReactNode }) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const location = useLocation()

  return (
    <div className="min-h-screen w-full bg-slate-200/70 flex justify-center sm:py-6">
      <div className="w-full max-w-[430px] min-h-screen sm:min-h-[840px] sm:rounded-[2.25rem] bg-[#F8FAFC] sm:border sm:border-slate-200/90 shadow-2xl shadow-slate-900/10 flex flex-col relative overflow-hidden">
        <main className="flex-1 overflow-y-auto pb-24">{children}</main>

        <nav className="sticky bottom-0 left-0 right-0 bg-white/95 backdrop-blur-md border-t border-slate-200/70 px-2 py-2 flex justify-around z-20">
          {tabs.map(({ key, path, Icon, fallback }) => {
            const active = location.pathname === path
            return (
              <button
                key={key}
                type="button"
                onClick={() => navigate(path)}
                className={`flex-1 py-1.5 rounded-2xl flex flex-col items-center gap-1 text-[11px] transition-all ${
                  active
                    ? 'text-emerald-700 font-bold bg-emerald-50'
                    : 'text-slate-400 hover:text-slate-700 font-medium'
                }`}
              >
                <Icon className={`w-5 h-5 ${active ? 'stroke-[2.25]' : 'stroke-[1.75]'}`} />
                <span>{t(`nav.${key}`, { defaultValue: fallback })}</span>
              </button>
            )
          })}
        </nav>
      </div>
    </div>
  )
}
