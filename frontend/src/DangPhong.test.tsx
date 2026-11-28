// @vitest-environment jsdom

import { act } from 'react'
import { createRoot, type Root } from 'react-dom/client'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { CongTacDangToa, KhoiDangPhong } from './DangPhong'

declare global { var IS_REACT_ACT_ENVIRONMENT: boolean | undefined }
const json = (b: unknown, status = 200) => new Response(JSON.stringify(b), { status, headers: { 'Content-Type': 'application/json' } })

describe('Đăng phòng công khai', () => {
  let container: HTMLDivElement
  let root: Root
  let calls: Array<{ url: string; method: string; body?: string }>
  beforeEach(() => {
    globalThis.IS_REACT_ACT_ENVIRONMENT = true
    calls = []
    vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      calls.push({ url, method, body: typeof init?.body === 'string' ? init.body : undefined })
      if (url === '/api/toa-nha/3/dang-cong-khai') return json({ dangCongKhai: method === 'PUT' ? JSON.parse(String(init?.body)).dangCongKhai : false })
      if (url === '/api/phong/7/thong-tin-cong-khai') return json(method === 'PUT' ? { ...JSON.parse(String(init?.body)), anhIds: [11, 12] } : { moTa: 'Cũ', tienIch: ['Ban công'], anhIds: [11, 12] })
      if (url === '/api/phong/7/anh/thu-tu') return new Response(null, { status: 204 })
      if (url.startsWith('/api/phong/7/anh/')) return new Response(null, { status: method === 'DELETE' ? 204 : 404 })
      return json({}, 404)
    }))
    container = document.createElement('div')
    document.body.append(container)
    root = createRoot(container)
  })
  afterEach(() => { act(() => root.unmount()); container.remove(); vi.unstubAllGlobals() })
  const bam = async (el: Element | null) => { await act(async () => (el as HTMLElement).click()) }

  it('công tắc toà gọi PUT /dang-cong-khai với giá trị mới', async () => {
    await act(async () => root.render(<CongTacDangToa token="t" toaId={3} />))
    const sw = await vi.waitFor(() => { const e = container.querySelector('input[role="switch"]') as HTMLInputElement; expect(e.disabled).toBe(false); return e })
    expect(sw.checked).toBe(false)
    await bam(sw)
    expect(calls.find((c) => c.method === 'PUT')).toMatchObject({ url: '/api/toa-nha/3/dang-cong-khai', body: '{"dangCongKhai":true}' })
    await vi.waitFor(() => expect((container.querySelector('input[role="switch"]') as HTMLInputElement).checked).toBe(true))
  })

  it('tab Đăng phòng gửi đúng payload mô tả + tiện ích; đổi thứ tự và xoá ảnh gọi đúng endpoint', async () => {
    await act(async () => root.render(<KhoiDangPhong token="t" phongId={7} />))
    await bam(container.querySelector('button.btn-secondary'))
    await vi.waitFor(() => expect(container.querySelector('textarea')).not.toBeNull())
    const ta = container.querySelector('textarea') as HTMLTextAreaElement
    await act(async () => { Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value')?.set?.call(ta, 'Phòng thoáng'); ta.dispatchEvent(new Event('input', { bubbles: true })) })
    const them = container.querySelector('.dp-them input') as HTMLInputElement
    await act(async () => { Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value')?.set?.call(them, 'Điều hoà'); them.dispatchEvent(new Event('input', { bubbles: true })) })
    await bam(container.querySelector('.dp-them button'))
    await bam(container.querySelector('button[type="submit"]'))
    expect(JSON.parse(calls.find((c) => c.url === '/api/phong/7/thong-tin-cong-khai' && c.method === 'PUT')!.body!)).toEqual({ moTa: 'Phòng thoáng', tienIch: ['Ban công', 'Điều hoà'] })

    await bam(container.querySelector('button[aria-label="Đưa ảnh 2 lên trước"]'))
    expect(calls.find((c) => c.url === '/api/phong/7/anh/thu-tu')).toMatchObject({ method: 'PUT', body: '{"anhIds":[12,11]}' })
    await bam(container.querySelector('button[aria-label="Xoá ảnh 1"]'))
    expect(calls.some((c) => c.method === 'DELETE' && c.url === '/api/phong/7/anh/12')).toBe(true)
  })
})
