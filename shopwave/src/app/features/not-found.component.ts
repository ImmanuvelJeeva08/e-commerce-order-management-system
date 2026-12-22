import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<section class="container page"><div class="panel empty"><h3>Page not found</h3><p>The page you are looking for does not exist.</p><a class="btn btn-primary" routerLink="/">Go to the shop</a></div></section>`,
})
export class NotFoundComponent {}
