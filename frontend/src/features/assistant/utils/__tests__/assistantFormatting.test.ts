import { describe, expect, it } from 'vitest';

import {
  parseAssistantReplyBlocks,
  parseInlineSegments,
} from '@/features/assistant/utils/assistantFormatting';

describe('assistantFormatting', () => {
  it('splits bold markdown segments safely without HTML injection', () => {
    const segments = parseInlineSegments('Trạm **THE MARC 88 TOWER** công suất **120 kW**');

    expect(segments).toEqual([
      { type: 'text', content: 'Trạm ' },
      { type: 'bold', content: 'THE MARC 88 TOWER' },
      { type: 'text', content: ' công suất ' },
      { type: 'bold', content: '120 kW' },
    ]);
  });

  it('converts headings, bullets, and paragraphs into clean UI blocks', () => {
    const raw = `
### Kết quả tìm trạm
* **Trạm A** cách 1,2 km
- **Trạm B** cách 2,0 km
> Bản đồ EVRoute đã được cập nhật.
`;
    const blocks = parseAssistantReplyBlocks(raw);

    expect(blocks).toHaveLength(4);
    expect(blocks[0]?.type).toBe('paragraph');
    expect(blocks[1]?.type).toBe('bullet');
    expect(blocks[2]?.type).toBe('bullet');
    expect(blocks[3]?.type).toBe('paragraph');
  });
});
