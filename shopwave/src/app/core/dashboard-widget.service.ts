import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API } from './api';
import {
  ApiResponse, DashboardWidget, DashboardWidgetQueryResult, DashboardWidgetRequest,
} from './models';

@Injectable({ providedIn: 'root' })
export class DashboardWidgetService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/admin/dashboard/widgets`;

  list(activeOnly = false): Observable<DashboardWidget[]> {
    const path = activeOnly ? '/active' : '';
    return this.http.get<ApiResponse<DashboardWidget[]>>(this.base + path).pipe(map(r => r.data ?? []));
  }

  create(request: DashboardWidgetRequest): Observable<DashboardWidget> {
    return this.http.post<ApiResponse<DashboardWidget>>(this.base, request).pipe(map(r => r.data));
  }

  update(uuid: string, request: DashboardWidgetRequest): Observable<DashboardWidget> {
    return this.http.put<ApiResponse<DashboardWidget>>(`${this.base}/${uuid}`, request).pipe(map(r => r.data));
  }

  delete(uuid: string): Observable<void> {
    return this.http.delete<ApiResponse<void>>(`${this.base}/${uuid}`).pipe(map(() => undefined));
  }

  preview(querySql: string): Observable<DashboardWidgetQueryResult> {
    return this.http.post<ApiResponse<DashboardWidgetQueryResult>>(`${this.base}/preview`, { querySql })
      .pipe(map(r => r.data));
  }

  data(uuid: string): Observable<DashboardWidgetQueryResult> {
    return this.http.get<ApiResponse<DashboardWidgetQueryResult>>(`${this.base}/${uuid}/data`)
      .pipe(map(r => r.data));
  }
}
