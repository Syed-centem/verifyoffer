import { createWorker } from 'tesseract.js';

export async function ocrImagesToText(images, onProgress) {
  if (!images || images.length === 0) return '';

  const worker = await createWorker('eng', 1, {
    workerPath: '/tesseract/worker.min.js',
    corePath: '/tesseract',
    langPath: '/tessdata',
    logger: (m) => {
      if (m.status === 'recognizing text' && typeof m.progress === 'number') {
        onProgress?.({ progress: m.progress });
      }
    },
  });

  try {
    const chunks = [];
    for (let i = 0; i < images.length; i++) {
      const img = images[i];
      onProgress?.({
        currentImage: i + 1,
        totalImages: images.length,
        pageNumber: img.pageNumber,
        sourceType: img.sourceType,
        progress: 0,
      });
      const { data } = await worker.recognize(img.dataUrl);
      const cleaned = (data?.text || '').trim();
      if (cleaned) {
        const tag = img.sourceType === 'EMBEDDED_IMAGE' ? 'Embedded Image' : 'Scanned Page';
        chunks.push(`[Page ${img.pageNumber} · ${tag} OCR]\n${cleaned}`);
      }
    }
    return chunks.join('\n\n');
  } finally {
    await worker.terminate();
  }
}
