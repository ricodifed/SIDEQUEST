import { isStaleChunkError } from './app-status.service';

describe('isStaleChunkError', () => {
  it('recognises errors of chunks removed by a new deployment', () => {
    expect(isStaleChunkError(new TypeError('Failed to fetch dynamically imported module: http://x/chunk-A.js'))).toBe(true);
    expect(isStaleChunkError(new Error('Importing a module script failed.'))).toBe(true);
  });

  it('ignores other errors', () => {
    expect(isStaleChunkError(new Error('Cannot read properties of undefined'))).toBe(false);
    expect(isStaleChunkError('boom')).toBe(false);
  });
});
