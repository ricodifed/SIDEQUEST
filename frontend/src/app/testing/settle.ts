import { ComponentFixture } from '@angular/core/testing';

/** Nei test: lascia completare le promise della risposta HTTP simulata, poi attende il rendering. */
export async function settle(fixture: ComponentFixture<unknown>): Promise<void> {
  await new Promise((resolve) => setTimeout(resolve));
  await fixture.whenStable();
}
