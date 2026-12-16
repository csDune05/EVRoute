import { describe, expect, it } from 'vitest';

import {
  parseAssistantReplyBlocks,
  parseInlineSegments,
} from '@/features/assistant/utils/assistantFormatting';

describe('assistantFormatting', () => {
  it('parses bold, italic, and inline code segments safely without HTML injection', () => {
    const segments = parseInlineSegments(
      'Trạm **THE MARC 88 TOWER** công suất `120 kW` (*đang mở*)',
    );

    expect(segments).toEqual([
      { type: 'text', content: 'Trạm ' },
      { type: 'bold', content: 'THE MARC 88 TOWER' },
      { type: 'text', content: ' công suất ' },
      { type: 'code', content: '120 kW' },
      { type: 'text', content: ' (' },
      { type: 'italic', content: 'đang mở' },
      { type: 'text', content: ')' },
    ]);
  });

  it('groups numbered or bold station headers together with their nested attribute bullets', () => {
    const raw = `
Dưới đây là các trạm quanh Mỹ Đình:

1. **Khu đô thị Vinhomes Smart City (Đổi pin)**
  - **Địa chỉ:** Nam Từ Liêm, Hà Nội
  - **Khoảng cách:** ~673 m
2. **Quán ăn Xôi Xôi (Sạc xe máy điện)**
  - **Địa chỉ:** Nguyễn Cơ Thạch, Hà Nội
  - **Công suất:** 2.5 kW

*(Lưu ý: Bản đồ EVRoute đã được cập nhật.)*
`;
    const blocks = parseAssistantReplyBlocks(raw);

    expect(blocks).toHaveLength(4);
    expect(blocks[0]?.type).toBe('paragraph');
    expect(blocks[1]?.type).toBe('group');
    if (blocks[1]?.type === 'group') {
      expect(blocks[1].item.badge).toBe('1');
      expect(blocks[1].item.children).toHaveLength(2);
    }
    expect(blocks[2]?.type).toBe('group');
    if (blocks[2]?.type === 'group') {
      expect(blocks[2].item.badge).toBe('2');
      expect(blocks[2].item.children).toHaveLength(2);
    }
    expect(blocks[3]?.type).toBe('note');
  });

  it('groups flat bold station header bullets with following attribute bullets', () => {
    const raw = `
* **Vinhomes Smart City (Đổi pin)**
* **Địa chỉ:** Nam Từ Liêm
* **Khoảng cách:** ~673 m
* **Quán ăn Xôi Xôi**
* **Địa chỉ:** Nguyễn Cơ Thạch
`;
    const blocks = parseAssistantReplyBlocks(raw);

    expect(blocks).toHaveLength(2);
    expect(blocks[0]?.type).toBe('group');
    if (blocks[0]?.type === 'group') {
      expect(blocks[0].item.children).toHaveLength(2);
    }
    expect(blocks[1]?.type).toBe('group');
    if (blocks[1]?.type === 'group') {
      expect(blocks[1].item.children).toHaveLength(1);
    }
  });
});
