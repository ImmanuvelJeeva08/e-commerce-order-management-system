import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API } from './api';
import { ApiResponse, CurrentUser, CustomerDetails } from './models';

@Injectable({ providedIn: 'root' })
export class CustomerService {
  private readonly http = inject(HttpClient);

  /** The signed-in customer's own profile (the JWT carries no user id, so this is how the UI learns it). */
  me(): Observable<CurrentUser> {
    return this.http.get<ApiResponse<CurrentUser>>(`${API}/api/customer/me`).pipe(map(r => r.data));
  }

  details(customerId: string): Observable<CustomerDetails> {
    return this.http.get<ApiResponse<CustomerDetails>>(`${API}/api/customer/get/${customerId}`).pipe(map(r => r.data));
  }
}
