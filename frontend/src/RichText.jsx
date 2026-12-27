import { useState } from 'react'

// never use HTML here: a lesson could contain a script
export default function RichText({ t, text, heading: Heading = 'h2' }) {
  return (
    <div className="lesson-content" dir="auto">
      {toBlocks(text).map((block, index) => <Block key={index} t={t} block={block} Heading={Heading} />)}
    </div>
  )
}

const HEADING = /^#{2,4} /
const LIST_ITEM = /^\s*(?:-|\d+\.)\s+/

function toBlocks(text) {
  const lines = text.replaceAll('\r\n', '\n').split('\n')
  const blocks = []
  let index = 0
  const takeWhile = (test) => {
    const taken = []
    while (index < lines.length && test(lines[index])) taken.push(lines[index++])
    return taken
  }

  while (index < lines.length) {
    const line = lines[index]
    if (!line.trim()) {
      index += 1
    } else if (line.startsWith('```')) {
      index += 1
      blocks.push({ type: 'code', text: takeWhile((one) => !one.startsWith('```')).join('\n') })
      index += 1
    } else if (HEADING.test(line)) {
      index += 1
      blocks.push({ type: 'heading', text: line.replace(HEADING, '') })
    } else if (line.startsWith('|')) {
      const rows = takeWhile((one) => one.startsWith('|')).map((row) => row.trim().slice(1, -1).split('|').map((cell) => cell.trim()))
      const [head, ...body] = rows.filter((row) => !row.every((cell) => /^:?-+:?$/.test(cell)))
      if (head) blocks.push({ type: 'table', head, body })
    } else if (LIST_ITEM.test(line)) {
      const ordered = /^\s*\d/.test(line)
      blocks.push({ type: 'list', ordered, items: takeWhile((one) => LIST_ITEM.test(one)).map((item) => item.replace(LIST_ITEM, '')) })
    } else {
      const paragraph = [line]
      index += 1
      paragraph.push(...takeWhile((one) => one.trim() && !/^(```|\|)/.test(one) && !HEADING.test(one) && !LIST_ITEM.test(one)))
      blocks.push({ type: 'paragraph', text: paragraph.join('\n') })
    }
  }
  return blocks
}

function Block({ t, block, Heading }) {
  if (block.type === 'code') return <CodeBlock t={t} text={block.text} />
  if (block.type === 'heading') return <Heading><Inline text={block.text} /></Heading>
  if (block.type === 'table') {
    return (
      // so the keyboard can scroll it
      <div className="table-box" tabIndex={0}>
        <table>
          <thead><tr>{block.head.map((cell, index) => <th key={index} scope="col"><Inline text={cell} /></th>)}</tr></thead>
          <tbody>
            {block.body.map((row, index) => (
              <tr key={index}>{row.map((cell, column) => <td key={column}><Inline text={cell} /></td>)}</tr>
            ))}
          </tbody>
        </table>
      </div>
    )
  }
  if (block.type === 'list') {
    const List = block.ordered ? 'ol' : 'ul'
    return <List>{block.items.map((item, index) => <li key={index}><Inline text={item} /></li>)}</List>
  }
  return <p><Inline text={block.text} /></p>
}

const MARKS = /(`[^`]+`|\*\*[^*]+\*\*|(?<![\w*])\*[^*\s](?:[^*]*[^*\s])?\*(?![\w*])|\[[^\]]+\]\(https?:\/\/[^)\s]+\))/

// every second part is a mark
function Inline({ text }) {
  return text.split(MARKS).map((part, index) => {
    if (index % 2 === 0) return part
    if (part.startsWith('`')) return <code key={index} dir="ltr">{part.slice(1, -1)}</code>
    if (part.startsWith('**')) return <strong key={index}>{part.slice(2, -2)}</strong>
    if (part.startsWith('*')) return <em key={index}>{part.slice(1, -1)}</em>
    const [, label, address] = part.match(/^\[(.+)\]\((.+)\)$/)
    return <a key={index} href={address}>{label}</a>
  })
}

function CodeBlock({ t, text }) {
  const [copied, setCopied] = useState(false)

  async function copy() {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      setTimeout(() => setCopied(false), 2000)
    } catch {
      // not allowed, the text can still be selected
    }
  }

  return (
    <div className="code-block" dir="ltr">
      <pre tabIndex={0}><code>{text}</code></pre>
      <button type="button" className="link" onClick={copy}>{copied ? t.lesson.copied : t.lesson.copy}</button>
    </div>
  )
}
