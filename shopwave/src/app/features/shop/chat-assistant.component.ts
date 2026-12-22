import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { AssistantMessage, ChatAssistantService } from '../../core/chat-assistant.service';
import { errorMessage } from '../../core/api';

@Component({
  selector: 'app-chat-assistant',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (auth.isCustomer()) {
      <button class="assistant-launcher" type="button" (click)="toggle()"
              [attr.aria-expanded]="open()" aria-label="Open Shopwave AI assistant">
        <span class="sparkle">✦</span> Ask Shopwave
      </button>

      @if (open()) {
        <section class="assistant-panel" aria-label="Shopwave AI assistant">
          <header class="assistant-header">
            <div>
              <strong>Shopwave Assistant</strong>
              <div class="sub">Shopping and order support</div>
            </div>
            <button type="button" class="close" (click)="open.set(false)" aria-label="Close assistant">×</button>
          </header>

          <div class="messages">
            @if (messages().length === 0) {
              <div class="bubble assistant">
                Hi! I can help you find products, check your orders and payments, or answer store questions. What can I help you with?
              </div>
            }
            @for (message of messages(); track $index) {
              <div class="bubble" [class.user]="message.role === 'user'" [class.assistant]="message.role === 'assistant'">
                {{ message.content }}
              </div>
            }
            @if (sending()) {
              <div class="bubble assistant typing">Thinking…</div>
            }
          </div>

          <form class="composer" (ngSubmit)="send()">
            <input name="message" [(ngModel)]="draft" [disabled]="sending()"
                   placeholder="Ask about products, orders or payments…" autocomplete="off"
                   aria-label="Message the AI assistant">
            <button type="submit" [disabled]="sending() || !draft.trim()" aria-label="Send message">Send</button>
          </form>
          <div class="disclaimer">AI responses can make mistakes. Verify important payment information in your account.</div>
        </section>
      }
    }
  `,
  styles: [`
    :host { position: fixed; right: 24px; bottom: 24px; z-index: 80; font-family: inherit; }
    .assistant-launcher { border: 0; border-radius: 999px; padding: 13px 19px; background: #172b4d; color: #fff; font-weight: 700; box-shadow: 0 8px 28px #14213d38; cursor: pointer; }
    .sparkle { margin-right: 7px; color: #f5c76b; }
    .assistant-panel { position: absolute; right: 0; bottom: 62px; width: min(390px, calc(100vw - 32px)); height: min(570px, calc(100vh - 120px)); display: flex; flex-direction: column; overflow: hidden; background: var(--surface, #fff); border: 1px solid var(--line, #ddd); border-radius: 16px; box-shadow: 0 18px 55px #172b4d30; }
    .assistant-header { display: flex; justify-content: space-between; align-items: center; padding: 15px 17px; color: #fff; background: #172b4d; }
    .sub { margin-top: 3px; font-size: .78rem; opacity: .8; }
    .close { border: 0; background: transparent; color: #fff; font-size: 1.6rem; cursor: pointer; }
    .messages { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; padding: 15px; background: #f7f9fc; }
    .bubble { max-width: 88%; padding: 10px 12px; border-radius: 13px; font-size: .9rem; line-height: 1.5; white-space: pre-wrap; overflow-wrap: anywhere; }
    .bubble.assistant { align-self: flex-start; background: #fff; color: #243247; border: 1px solid #e6eaf0; border-bottom-left-radius: 4px; }
    .bubble.user { align-self: flex-end; background: #dceaff; color: #15345c; border-bottom-right-radius: 4px; }
    .typing { color: #69788b; font-style: italic; }
    .composer { display: flex; gap: 8px; padding: 12px; border-top: 1px solid var(--line, #ddd); }
    .composer input { flex: 1; min-width: 0; border: 1px solid #d7dce4; border-radius: 9px; padding: 10px; font: inherit; }
    .composer button { border: 0; border-radius: 9px; padding: 0 15px; background: #2463b5; color: #fff; font-weight: 700; cursor: pointer; }
    .composer button:disabled { opacity: .5; cursor: not-allowed; }
    .disclaimer { padding: 0 12px 10px; color: #7b8796; font-size: .68rem; text-align: center; }
    @media (max-width: 480px) { :host { right: 12px; bottom: 12px; } .assistant-panel { right: 0; width: calc(100vw - 24px); height: min(590px, calc(100vh - 95px)); } }
  `],
})
export class ChatAssistantComponent {
  readonly auth = inject(AuthService);
  private readonly assistant = inject(ChatAssistantService);

  readonly open = signal(false);
  readonly messages = signal<AssistantMessage[]>([]);
  readonly sending = signal(false);
  readonly conversationId = crypto.randomUUID();
  draft = '';

  toggle(): void {
    this.open.update(value => !value);
  }

  send(): void {
    const message = this.draft.trim();
    if (!message || this.sending()) return;

    const history = this.messages().slice(-16);
    this.messages.update(current => [...current, { role: 'user' as const, content: message }]);
    this.draft = '';
    this.sending.set(true);

    this.assistant.send(this.conversationId, message, history).subscribe({
      next: response => {
        this.messages.update(current => [...current, {
          role: 'assistant' as const,
          content: response.response || 'I could not prepare a response. Please try again.',
        }]);
        this.sending.set(false);
      },
      error: err => {
        this.messages.update(current => [...current, {
          role: 'assistant' as const,
          content: errorMessage(err, 'The assistant is temporarily unavailable. Please try again.'),
        }]);
        this.sending.set(false);
      },
    });
  }
}
