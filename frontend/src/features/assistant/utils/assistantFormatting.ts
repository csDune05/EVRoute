export interface TextInlineSegment {
  type: 'text' | 'bold' | 'italic' | 'code';
  content: string;
}

export interface GroupedListItem {
  badge: string | null;
  titleSegments: TextInlineSegment[];
  children: TextInlineSegment[][];
}

export type FormattedMessageBlock =
  | { type: 'heading'; segments: TextInlineSegment[] }
  | { type: 'paragraph'; segments: TextInlineSegment[] }
  | { type: 'note'; segments: TextInlineSegment[] }
  | { type: 'group'; item: GroupedListItem }
  | { type: 'bullet'; segments: TextInlineSegment[] }
  | { type: 'table'; headers: string[]; rows: string[][] };

const INLINE_TOKEN_REGEX = /(\*\*[^*]+\*\*|`[^`]+`|\*[^*\n]+\*)/g;

export function parseInlineSegments(line: string): TextInlineSegment[] {
  const segments: TextInlineSegment[] = [];
  let lastIndex = 0;

  for (const match of line.matchAll(INLINE_TOKEN_REGEX)) {
    const token = match[0];
    const index = match.index ?? 0;

    if (index > lastIndex) {
      segments.push({ type: 'text', content: line.slice(lastIndex, index) });
    }

    if (token.startsWith('**') && token.endsWith('**')) {
      segments.push({ type: 'bold', content: token.slice(2, -2) });
    } else if (token.startsWith('`') && token.endsWith('`')) {
      segments.push({ type: 'code', content: token.slice(1, -1) });
    } else if (token.startsWith('*') && token.endsWith('*')) {
      segments.push({ type: 'italic', content: token.slice(1, -1) });
    } else {
      segments.push({ type: 'text', content: token });
    }

    lastIndex = index + token.length;
  }

  if (lastIndex < line.length) {
    segments.push({ type: 'text', content: line.slice(lastIndex) });
  }

  return segments.length > 0 ? segments : [{ type: 'text', content: line }];
}

function isTableSeparator(trimmed: string): boolean {
  return /^\|?[\s:-]+\|[\s|:-]*$/.test(trimmed);
}

function splitTableRow(trimmed: string): string[] {
  return trimmed
    .replace(/^\|/, '')
    .replace(/\|$/, '')
    .split('|')
    .map((cell) => cell.trim());
}

function isAttributeLine(content: string): boolean {
  return /^\*\*[^*]+:\*\*/.test(content) || /^[A-ZĐÀ-Ỹ][^:]{1,28}:\s+/.test(content);
}

export function parseAssistantReplyBlocks(rawReply: string): FormattedMessageBlock[] {
  const rawLines = rawReply.replace(/\r\n/g, '\n').split('\n');
  const blocks: FormattedMessageBlock[] = [];

  let i = 0;
  let activeGroup: GroupedListItem | null = null;

  const flushGroup = () => {
    if (activeGroup) {
      blocks.push({ type: 'group', item: activeGroup });
      activeGroup = null;
    }
  };

  while (i < rawLines.length) {
    const rawLine = rawLines[i] ?? '';
    const trimmed = rawLine.trim();

    if (!trimmed) {
      i += 1;
      continue;
    }

    // Markdown table block
    if (trimmed.includes('|') && i + 1 < rawLines.length && isTableSeparator((rawLines[i + 1] ?? '').trim())) {
      flushGroup();
      const headers = splitTableRow(trimmed);
      i += 2;
      const rows: string[][] = [];
      while (i < rawLines.length) {
        const rowTrimmed = (rawLines[i] ?? '').trim();
        if (!rowTrimmed || !rowTrimmed.includes('|')) {
          break;
        }
        if (!isTableSeparator(rowTrimmed)) {
          rows.push(splitTableRow(rowTrimmed));
        }
        i += 1;
      }
      blocks.push({ type: 'table', headers, rows });
      continue;
    }

    // Heading (### ...)
    const headingMatch = trimmed.match(/^#{1,4}\s+(.+)$/);
    if (headingMatch) {
      flushGroup();
      blocks.push({
        type: 'heading',
        segments: parseInlineSegments(headingMatch[1] ?? ''),
      });
      i += 1;
      continue;
    }

    // Quote / note line (> ... or *(Lưu ý:...)*)
    if (trimmed.startsWith('>')) {
      flushGroup();
      blocks.push({
        type: 'note',
        segments: parseInlineSegments(trimmed.replace(/^>\s*/, '')),
      });
      i += 1;
      continue;
    }

    const leadingSpaces = rawLine.length - rawLine.trimStart().length;
    const numberedMatch = trimmed.match(/^(\d+)[.)]\s+(.+)$/);
    const bulletMatch = trimmed.match(/^[-*•]\s+(.+)$/);

    // Numbered item -> starts a new distinct group card (e.g. "1. **Trạm A**")
    if (numberedMatch) {
      flushGroup();
      activeGroup = {
        badge: numberedMatch[1] ?? null,
        titleSegments: parseInlineSegments(numberedMatch[2] ?? ''),
        children: [],
      };
      i += 1;
      continue;
    }

    if (bulletMatch) {
      const content = bulletMatch[1] ?? '';
      const isIndented = leadingSpaces >= 2;
      const isBoldHeaderOnly = /^\*\*[^*]+\*\*(\s*\([^)]+\))?$/.test(content) && !isAttributeLine(content);

      // Indented bullet OR attribute bullet ("**Địa chỉ:** ...") attaches to current group card
      if (activeGroup && (isIndented || isAttributeLine(content))) {
        activeGroup.children.push(parseInlineSegments(content));
        i += 1;
        continue;
      }

      // Top-level bold header bullet (e.g. "* **Khu đô thị Vinhomes Smart City (Đổi pin)**")
      // starts a grouped card if followed by indented or attribute bullets
      if (isBoldHeaderOnly) {
        flushGroup();
        activeGroup = {
          badge: null,
          titleSegments: parseInlineSegments(content),
          children: [],
        };
        i += 1;
        continue;
      }

      flushGroup();
      blocks.push({
        type: 'bullet',
        segments: parseInlineSegments(content),
      });
      i += 1;
      continue;
    }

    // Plain paragraph or italicized note
    flushGroup();
    if (/^\*[^*].*\*$/.test(trimmed)) {
      blocks.push({
        type: 'note',
        segments: parseInlineSegments(trimmed),
      });
    } else {
      blocks.push({
        type: 'paragraph',
        segments: parseInlineSegments(trimmed),
      });
    }
    i += 1;
  }

  flushGroup();

  return blocks;
}
