import { MAX_IMAGE_BYTES, validateImage } from './proof-form';

function file(type: string, size: number): File {
  return new File([new Uint8Array(size)], 'x', { type });
}

describe('validateImage', () => {
  it('accepts supported images up to the limit', () => {
    expect(validateImage(file('image/png', 10))).toBeNull();
    expect(validateImage(file('image/jpeg', MAX_IMAGE_BYTES))).toBeNull();
    expect(validateImage(file('image/webp', 1))).toBeNull();
    expect(validateImage(null)).toBeNull();
  });

  it('rejects other types and files over the limit', () => {
    expect(validateImage(file('image/gif', 10))).toContain('PNG');
    expect(validateImage(file('text/html', 10))).toContain('PNG');
    expect(validateImage(file('image/png', MAX_IMAGE_BYTES + 1))).toContain('5 MB');
  });
});
