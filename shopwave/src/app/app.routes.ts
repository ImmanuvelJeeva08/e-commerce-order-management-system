import { Routes } from '@angular/router';
import { adminGuard, customerGuard, guestGuard, shopperGuard } from './core/guards';

const paymentResult = () => import('./features/payment/payment-result.component').then(m => m.PaymentResultComponent);

/** Every screen is lazy-loaded, so visitors only download the code for the pages they open. */
export const routes: Routes = [
  {
    path: 'manage',
    canActivate: [adminGuard],
    loadComponent: () => import('./layout/admin-layout.component').then(m => m.AdminLayoutComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', title: 'Dashboard · Shopwave Admin', loadComponent: () => import('./features/admin/dashboard.component').then(m => m.AdminDashboardComponent) },
      { path: 'widgets', title: 'Widget Configuration · Shopwave Admin', loadComponent: () => import('./features/admin/widget-configuration.component').then(m => m.WidgetConfigurationComponent) },
      { path: 'products', title: 'Products · Shopwave Admin', loadComponent: () => import('./features/admin/admin-products.component').then(m => m.AdminProductsComponent) },
    ],
  },
  {
    path: '',
    loadComponent: () => import('./layout/shell.component').then(m => m.ShellComponent),
    children: [
      { path: '', pathMatch: 'full', title: 'Shopwave', canActivate: [shopperGuard], loadComponent: () => import('./features/shop/product-list.component').then(m => m.ProductListComponent) },
      { path: 'product/:id', title: 'Product · Shopwave', canActivate: [shopperGuard], loadComponent: () => import('./features/shop/product-detail.component').then(m => m.ProductDetailComponent) },
      { path: 'cart', title: 'Cart · Shopwave', canActivate: [shopperGuard], loadComponent: () => import('./features/shop/cart.component').then(m => m.CartComponent) },
      { path: 'checkout', title: 'Checkout · Shopwave', canActivate: [customerGuard], loadComponent: () => import('./features/shop/checkout.component').then(m => m.CheckoutComponent) },
      { path: 'order-success', title: 'Order status · Shopwave', canActivate: [customerGuard], loadComponent: () => import('./features/shop/order-result.component').then(m => m.OrderResultComponent) },
      // Razorpay sends the customer's browser back here after paying. The same page is also registered under the
      // path the payment service uses today as callback-url (/api/payments/razorpay/callback), so either works.
      { path: 'payment-result', title: 'Payment status · Shopwave', canActivate: [customerGuard], loadComponent: paymentResult },
      { path: 'api/payments/razorpay/callback', title: 'Payment status · Shopwave', canActivate: [customerGuard], loadComponent: paymentResult },
      { path: 'orders', title: 'My orders · Shopwave', canActivate: [customerGuard], loadComponent: () => import('./features/shop/order-history.component').then(m => m.OrderHistoryComponent) },
      { path: 'profile', title: 'My account · Shopwave', canActivate: [customerGuard], loadComponent: () => import('./features/shop/profile.component').then(m => m.ProfileComponent) },
      { path: 'login', title: 'Sign in · Shopwave', canActivate: [guestGuard], loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
      { path: 'register', title: 'Create account · Shopwave', canActivate: [guestGuard], loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent) },
      { path: '**', title: 'Not found · Shopwave', loadComponent: () => import('./features/not-found.component').then(m => m.NotFoundComponent) },
    ],
  },
];
