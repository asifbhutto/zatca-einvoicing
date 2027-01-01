import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1',
  headers: { 'Content-Type': 'application/json' }
})

// Attach JWT token to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Handle 401 → clear session and redirect to login
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('egsUnitId')
      localStorage.removeItem('businessName')
      localStorage.removeItem('email')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export interface EgsUnit {
  id: number
  businessName: string
  vatNumber: string
  crn: string
  branchName: string
  deviceUuid: string
  productionToken: string | null
  lastIcv: number
  lastInvoiceHash: string
  streetName: string
  buildingNumber: string
  district: string
  city: string
  postalCode: string
}

export interface InvoiceRecord {
  id: number
  egsUnitId: number
  invoiceNumber: string
  uuid: string
  icv: number
  invoiceHash: string
  itemName: string
  subtotal: number
  vatAmount: number
  totalAmount: number
  qrCodeBase64: string
  zatcaStatus: string
  issuedAt: string
}

export interface SupplierReceipt {
  id: number
  egsUnitId: number
  sellerName: string
  sellerVatNumber: string
  validSaudiVat: boolean
  receiptTimestamp: string
  totalWithVat: number
  vatAmount: number
  rawQrBase64: string
  scannedAt: string
}

export interface VatSummary {
  egsUnitId: number
  collectedOutputVatSar: number
  deductibleInputVatSar: number
  netZatcaPayableSar: number
}

export interface PlanStatus {
  egsUnitId: number
  planType: string
  monthlyInvoiceCount: number
  monthlyLimit: number
  planExpiryDate: string | null
  quotaResetDate: string | null
}

export interface AuthResponse {
  token: string
  userId: number
  email: string
  egsUnitId?: number | null
}

const AUTH_BASE = import.meta.env.VITE_API_ROOT || 'http://localhost:8080'

export const apiClient = {
  // Auth endpoints — email + password only; egsUnitId is linked automatically during onboarding
  register: (data: { email: string; password: string }) =>
    axios.post<AuthResponse>(`${AUTH_BASE}/api/auth/register`, data),

  login: (data: { email: string; password: string }) =>
    axios.post<AuthResponse>(`${AUTH_BASE}/api/auth/login`, data),

  me: () =>
    axios.get<{ userId: number; email: string; egsUnitId: number | null }>(
      `${AUTH_BASE}/api/auth/me`,
      { headers: { Authorization: `Bearer ${localStorage.getItem('token')}` } }
    ),

  // Fatoora endpoints
  onboard: (data: {
    businessName: string
    vatNumber: string
    crn: string
    branchName: string
    otp: string
    streetName: string
    buildingNumber: string
    district: string
    city: string
    postalCode: string
  }) => api.post<EgsUnit>('/fatoora/onboard', data),

  activate: (egsUnitId: number) =>
    api.post<EgsUnit>(`/fatoora/activate/${egsUnitId}`),

  createInvoice: (data: {
    egsUnitId: number
    itemName: string
    quantity: number
    unitPriceExclVat: number
  }) => api.post<InvoiceRecord>('/fatoora/invoices', data),

  decodeQr: (qrBase64: string) =>
    api.post<Record<string, unknown>>('/fatoora/supplier-receipts/decode-qr', { qrBase64 }),

  saveReceipt: (data: {
    egsUnitId: number
    qrBase64: string
    receiptImageUrl: string | null
  }) => api.post<SupplierReceipt>('/fatoora/supplier-receipts', data),

  listReceipts: (egsUnitId: number) =>
    api.get<SupplierReceipt[]>(`/fatoora/supplier-receipts/${egsUnitId}`),

  getVatSummary: (egsUnitId: number) =>
    api.get<VatSummary>(`/fatoora/vat-summary/${egsUnitId}`),

  getInvoicePdf: (invoiceId: number) =>
    api.get<Blob>(`/fatoora/invoices/${invoiceId}/pdf`, { responseType: 'blob' }),

  getPlan: (egsUnitId: number) =>
    api.get<PlanStatus>(`/fatoora/plan/${egsUnitId}`),

  upgradePlan: (egsUnitId: number, planType: string) =>
    api.post<PlanStatus>(`/fatoora/plan/upgrade/${egsUnitId}`, { planType })
}