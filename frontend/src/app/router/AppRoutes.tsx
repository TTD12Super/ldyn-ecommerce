import { Route, Routes } from 'react-router'
import { AppShell } from '../../components/layout/AppShell'
import { HomePage } from '../../pages/HomePage'
import { NotFoundPage } from '../../pages/NotFoundPage'
import { AdminPage } from '../../pages/AdminPage'
import { ProductsPage } from '../../pages/ProductsPage'
import { ProductDetailPage } from '../../pages/ProductDetailPage'
import { CartPage } from '../../pages/CartPage'
import { WishlistPage } from '../../pages/WishlistPage'
import { ComparePage } from '../../pages/ComparePage'
import { CheckoutPage } from '../../pages/CheckoutPage'
import { LoginPage } from '../../pages/LoginPage'
import { RegisterPage } from '../../pages/RegisterPage'
import { ForgotPasswordPage } from '../../pages/ForgotPasswordPage'
import { ResetPasswordPage } from '../../pages/ResetPasswordPage'
import { VerifyEmailPage } from '../../pages/VerifyEmailPage'
import { PaymentReturnPage } from '../../pages/PaymentReturnPage'
import { OrderHistoryPage } from '../../pages/OrderHistoryPage'
import { OrderDetailPage } from '../../pages/OrderDetailPage'
import { KnowledgePage } from '../../pages/KnowledgePage'
import { KnowledgeArticlePage } from '../../pages/KnowledgeArticlePage'
import { RequireAuth } from '../../features/auth/RequireAuth'

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route index element={<HomePage />} />
        <Route path="admin" element={<AdminPage />} />
        <Route path="products" element={<ProductsPage />} />
        <Route path="products/:slug" element={<ProductDetailPage />} />
        <Route path="knowledge" element={<KnowledgePage />} />
        <Route path="knowledge/:slug" element={<KnowledgeArticlePage />} />
        <Route path="cart" element={<CartPage />} />
        <Route path="wishlist" element={<WishlistPage />} />
        <Route path="compare" element={<ComparePage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="forgot-password" element={<ForgotPasswordPage />} />
        <Route path="reset-password" element={<ResetPasswordPage />} />
        <Route path="verify-email" element={<VerifyEmailPage />} />
        <Route path="payment-return" element={<PaymentReturnPage />} />
        <Route path="orders" element={<RequireAuth><OrderHistoryPage /></RequireAuth>} />
        <Route path="orders/:orderId" element={<RequireAuth><OrderDetailPage /></RequireAuth>} />
        <Route path="checkout" element={<RequireAuth><CheckoutPage /></RequireAuth>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
