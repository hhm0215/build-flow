import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import axiosInstance from './axiosInstance'
import { ApiResponse, Estimate, EstimateCreateRequest, EstimateUpdateRequest, ExportTemplateInfo, ParseResult, PhotoDraftResult, XlsxSyncPreview } from '../types'
import { SITES_KEY } from './sites.api'

export const ESTIMATES_KEY = {
  all: ['estimates'] as const,
  list: (params?: Record<string, string>) => ['estimates', 'list', params] as const,
  detail: (id: number) => ['estimates', 'detail', id] as const,
  exportTemplate: ['estimates', 'export-template'] as const,
}

const fetchEstimates = async (params?: Record<string, string>) => {
  const res = await axiosInstance.get<ApiResponse<Estimate[]>>('/estimates', { params })
  return res.data.data
}

const fetchEstimate = async (id: number) => {
  const res = await axiosInstance.get<ApiResponse<Estimate>>(`/estimates/${id}`)
  return res.data.data
}

const createEstimate = async (body: EstimateCreateRequest) => {
  const res = await axiosInstance.post<ApiResponse<Estimate>>('/estimates', body)
  return res.data.data
}

const updateEstimate = async ({ id, ...body }: EstimateUpdateRequest & { id: number }) => {
  const res = await axiosInstance.put<ApiResponse<Estimate>>(`/estimates/${id}`, body)
  return res.data.data
}

const deleteEstimate = async (id: number) => {
  await axiosInstance.delete(`/estimates/${id}`)
}

const confirmEstimate = async (id: number) => {
  const res = await axiosInstance.patch<ApiResponse<Estimate>>(`/estimates/${id}/confirm`)
  return res.data.data
}

const parseEstimateFile = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  const res = await axiosInstance.post<ApiResponse<ParseResult>>('/estimates/parse', formData, {
    timeout: 120_000,
  })
  return res.data.data
}

const createPhotoDraft = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  // 로컬 비전 모델은 사진 한 장에 1~2분 걸릴 수 있다(백엔드 판독 제한 180초)
  const res = await axiosInstance.post<ApiResponse<PhotoDraftResult>>('/estimates/photo-drafts', formData, {
    timeout: 200_000,
  })
  return res.data.data
}

export function useEstimates(params?: Record<string, string>) {
  return useQuery({
    queryKey: ESTIMATES_KEY.list(params),
    queryFn: () => fetchEstimates(params),
  })
}

export function useEstimate(id: number) {
  return useQuery({
    queryKey: ESTIMATES_KEY.detail(id),
    queryFn: () => fetchEstimate(id),
    enabled: !!id,
  })
}

export function useCreateEstimate() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: createEstimate,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ESTIMATES_KEY.all }),
  })
}

export function useUpdateEstimate() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: updateEstimate,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ESTIMATES_KEY.all }),
  })
}

export function useDeleteEstimate() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: deleteEstimate,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ESTIMATES_KEY.all }),
  })
}

export function useConfirmEstimate() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: confirmEstimate,
    onSuccess: async (estimate) => {
      await queryClient.invalidateQueries({ queryKey: ESTIMATES_KEY.all })
      // Kafka 집계는 비동기이므로 다음 현장 상세 진입 시 손익을 다시 읽게 만든다.
      await queryClient.invalidateQueries({ queryKey: SITES_KEY.profit(estimate.siteId), refetchType: 'none' })
    },
  })
}

export function useParseEstimateFile() {
  return useMutation({
    mutationFn: parseEstimateFile,
  })
}

export function useCreatePhotoDraft() {
  return useMutation({
    mutationFn: createPhotoDraft,
  })
}

const fetchExportTemplate = async () => {
  const res = await axiosInstance.get<ApiResponse<ExportTemplateInfo | null>>('/estimates/export-template')
  return res.data.data
}

const uploadExportTemplate = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  const res = await axiosInstance.post<ApiResponse<ExportTemplateInfo>>('/estimates/export-template', formData)
  return res.data.data
}

export function useExportTemplate() {
  return useQuery({
    queryKey: ESTIMATES_KEY.exportTemplate,
    queryFn: fetchExportTemplate,
  })
}

export function useUploadExportTemplate() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: uploadExportTemplate,
    onSuccess: () => qc.invalidateQueries({ queryKey: ESTIMATES_KEY.exportTemplate }),
  })
}

/** Content-Disposition의 filename*(UTF-8) 또는 filename 값. 없으면 null */
export function fileNameFromDisposition(header?: string | null): string | null {
  if (!header) return null
  const star = /filename\*=UTF-8''([^;]+)/i.exec(header)
  if (star) {
    try {
      return decodeURIComponent(star[1].trim())
    } catch {
      return null
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(header)
  return plain ? plain[1].trim() : null
}

export class EstimateExportError extends Error {
  constructor(message: string, readonly status?: number) {
    super(message)
  }
}

/** 견적을 등록된 회사 양식 엑셀로 내려받는다. 실패하면 서버 안내 문구를 담은 EstimateExportError */
export async function downloadEstimateXlsx(id: number): Promise<void> {
  let response
  try {
    response = await axiosInstance.get<Blob>(`/estimates/${id}/export`, { responseType: 'blob', timeout: 60_000 })
  } catch (cause: unknown) {
    const res = (cause as { response?: { status?: number; data?: unknown } })?.response
    let message = '엑셀을 만들지 못했습니다. 잠시 후 다시 시도해 주세요.'
    if (res?.data instanceof Blob) {
      try {
        const body = JSON.parse(await res.data.text()) as { error?: string }
        if (body.error) message = body.error
      } catch {
        // 본문이 JSON이 아니면 기본 문구
      }
    }
    throw new EstimateExportError(message, res?.status)
  }
  const name = fileNameFromDisposition(response.headers?.['content-disposition']) ?? `견적서_${id}.xlsx`
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = name
  document.body.appendChild(link)
  try {
    link.click()
  } finally {
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
}

const previewXlsxSync = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  const res = await axiosInstance.post<ApiResponse<XlsxSyncPreview>>('/estimates/xlsx-sync/preview', formData)
  return res.data.data
}

/** 엑셀에서 고친 견적서 파일 미리보기. 반영은 useUpdateEstimate로 한다 */
export function usePreviewXlsxSync() {
  return useMutation({ mutationFn: previewXlsxSync })
}
