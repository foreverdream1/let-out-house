import http from "./http";

/** 用户私有模型：只属于当前登录用户，他人不可见、不可用 */
export interface UserModelResponse {
  id: number;
  modelName: string;
  label: string | null;
  baseUrl: string;
  /** 掩码，如 sk-a****wxyz */
  apiKeyMask: string | null;
  /** 元/百万 token */
  inputPrice: number;
  outputPrice: number;
  status: number;
}

export interface UserModelSaveRequest {
  modelName: string;
  label?: string;
  baseUrl: string;
  /** 新建必填；编辑时留空表示不修改 */
  apiKey?: string;
  /** 元/百万 token，选填默认 0 */
  inputPrice?: number;
  outputPrice?: number;
  status?: number;
}

export const modelApi = {
  list: () => http.get<never, UserModelResponse[]>("/api/model/list"),
  create: (b: UserModelSaveRequest) => http.post<never, number>("/api/model", b),
  update: (id: number, b: UserModelSaveRequest) =>
    http.put<never, void>(`/api/model/${id}`, b),
  remove: (id: number) => http.delete<never, void>(`/api/model/${id}`),
};
