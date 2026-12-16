export interface TextInlineSegment {
  type: 'text' | 'bold';
  content: string;
}

export interface FormattedMessageBlock {
  type: 'paragraph' | 'bullet';
  segments: TextInlineSegment[];
}

export function parseInlineSegments(line: string): TextInlineSegment[] {
  const segments: TextInlineSegment[] = [];
  const regex = /\*\*([^*]+)\*\*/g;
  let lastIndex = 0;
  let match: RegExpExecArray | null = regex.exec(line);

  while (match !== null) {
    if (match.index > lastIndex) {
      segments.push({ type: 'text', content: line.slice(lastIndex, match.index) });
    }
    segments.push({ type: 'bold', content: match[1] ?? '' });
    lastIndex = match.index + match[0].length;
    match = regex.exec(line);
  }

  if (lastIndex < line.length) {
    segments.push({ type: 'text', content: line.slice(lastIndex) });
  }

  return segments.length > 0 ? segments : [{ type: 'text', content: line }];
}

export function parseAssistantReplyBlocks(rawReply: string): FormattedMessageBlock[] {
  const lines = rawReply
    .replace(/\r\n/g, '\n')
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0 && !/^\|?[\s:-]+\|[\s|:-]*$/.test(line));

  const blocks: FormattedMessageBlock[] = [];

  for (const line of lines) {
    const cleaned = line.replace(/^#{1,4}\s+/, '').replace(/^>\s*/, '');
    if (/^[-*•]\s+/.test(cleaned)) {
      blocks.push({
        type: 'bullet',
        segments: parseInlineSegments(cleaned.replace(/^[-*•]\s+/, '')),
      });
    } else {
      blocks.push({
        type: 'paragraph',
        segments: parseInlineSegments(cleaned),
      });
    }
  }

  return blocks;
}
