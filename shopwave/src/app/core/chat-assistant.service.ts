import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AI_API } from './api';

export interface AssistantMessage {
  role: 'user' | 'assistant';
  content: string;
}

export interface ChatResponse {
  response: string;
}

@Injectable({ providedIn: 'root' })
export class ChatAssistantService {
  private readonly http = inject(HttpClient);

  send(conversationId: string, message: string, history: AssistantMessage[]): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${AI_API}/api/chat`, {
      conversationId,
      message,
      history,
    });
  }
}
