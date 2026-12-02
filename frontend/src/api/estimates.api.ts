import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import axiosInstance from './axiosInstance'
import { ApiResponse, Estimate, EstimateCreateRequest, EstimateUpdateRequest, ParseResult, PhotoDraftResult } from '../types'
import { SITES_KEY } from './sites.api'

export const ESTIMATES_KEY = {
  all: ['estimates'] as const,
  list: (params?: Record<string, string>) => ['estimates', 'list', params] as const,
  detail: (id: number) => ['estimates', 'detail', id] as const,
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
