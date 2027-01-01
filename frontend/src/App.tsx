import { useEffect, type ReactNode } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import Layout from './components/Layout'
import WelcomePlans from './pages/WelcomePlans'
import Login from './pages/Login'
import Register from './pages/Register'
import Home from './pages/Home'
import NewInvoice from './pages/NewInvoice'
import ScanReceipt from './pages/ScanReceipt'
import VatSummary from './pages/VatSummary'
import Onboard from './pages/Onboard'
import Plan from './pages/Plan'

function RequireAuth({ children }: { children: ReactNode }) {
  const token = localStorage.getItem('token')
  if (!token) {
    return <Navigate to="/welcome" replace />
  }
  return <>{children}</>
}

export default function App() {
  const { i18n } = useTranslation()

  useEffect(() => {
    const dir = i18n.language === 'ar' || i18n.language === 'ur' ? 'rtl' : 'ltr'
    document.documentElement.dir = dir
    document.documentElement.lang = i18n.language
  }, [i18n.language])

  return (
    <BrowserRouter>
      <Routes>
        {/* Public Acquisition & Auth Routes */}
        <Route path="/welcome" element={<WelcomePlans />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        {/* Protected App Routes */}
        <Route
          path="/"
          element={
            <RequireAuth>
              <Layout>
                <Home />
              </Layout>
            </RequireAuth>
          }
        />
        <Route
          path="/invoice"
          element={
            <RequireAuth>
              <Layout>
                <NewInvoice />
              </Layout>
            </RequireAuth>
          }
        />
        <Route
          path="/scan"
          element={
            <RequireAuth>
              <Layout>
                <ScanReceipt />
              </Layout>
            </RequireAuth>
          }
        />
        <Route
          path="/vat"
          element={
            <RequireAuth>
              <Layout>
                <VatSummary />
              </Layout>
            </RequireAuth>
          }
        />
        <Route
          path="/onboard"
          element={
            <RequireAuth>
              <Layout>
                <Onboard />
              </Layout>
            </RequireAuth>
          }
        />
        <Route
          path="/plan"
          element={
            <RequireAuth>
              <Layout>
                <Plan />
              </Layout>
            </RequireAuth>
          }
        />

        {/* Fallback */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}