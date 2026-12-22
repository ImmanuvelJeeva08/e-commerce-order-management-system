import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API, toPageResponse } from './api';
import { AdminDashboard, AdminOrder, ApiResponse, OrderStatus, PageResponse } from './models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  orders(page: number, size: number, status?: OrderStatus | null): Observable<PageResponse<AdminOrder>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    return this.http
      .get<ApiResponse<unknown>>(`${API}/admin/orders`, { params })
      .pipe(map(r => toPageResponse<AdminOrder>(r.data)));
  }

  dashboard(): Observable<AdminDashboard> {
    return this.http.get<ApiResponse<AdminDashboard>>(`${API}/admin/dashboard`).pipe(map(r => r.data));
  }
}
