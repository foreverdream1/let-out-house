import http from "./http";
import type { PageResult } from "./agent";

/**
 * 知识库与知识库下的文档管理。
 *
 * 知识库：GET/POST /api/knowledge、GET/PUT/DELETE /api/knowledge/{id}
 * 文档：  /api/knowledge/{kbId}/documents
 */

export interface KnowledgeBaseResponse {
  id: number;
  kbCode: string;
  kbName: string;
  description: string | null;
  embeddingModel: string;
  collectionName: string;
  docCount: number;
  /** 1 启用 / 0 停用 */
  status: number;
  createdAt: string;
}

export interface KnowledgeBaseSaveRequest {
  kbCode: string;
  kbName: string;
  description?: string;
  embeddingModel?: string;
  status?: number;
}

export interface DocumentResponse {
  id: number;
  docName: string;
  fileType: string;
  /** 字节数，展示时自己格式化 */
  fileSize: number;
  chunkCount: number;
  /** 0 待解析 / 1 解析中 / 2 已完成 / 3 失败 */
  parseStatus: number;
  /** 仅 parseStatus=3 时有值 */
  failReason: string | null;
  createdAt: string;
}

export const PARSE_STATUS = {
  PENDING: 0,
  PARSING: 1,
  DONE: 2,
  FAILED: 3,
} as const;

export const ALLOWED_EXTENSIONS = ["pdf", "docx", "md", "txt"];
export const MAX_FILE_SIZE = 20 * 1024 * 1024;

export const knowledgeApi = {
  /* ---------------- 知识库 ---------------- */

  listKbs: (p: { pageNum?: number; pageSize?: number; keyword?: string } = {}) =>
    http.get<never, PageResult<KnowledgeBaseResponse>>("/api/knowledge/list", {
      params: p,
    }),

  getKb: (kbId: number) =>
    http.get<never, KnowledgeBaseResponse>(`/api/knowledge/${kbId}`),

  createKb: (req: KnowledgeBaseSaveRequest) =>
    http.post<never, number>("/api/knowledge", req),

  updateKb: (kbId: number, req: KnowledgeBaseSaveRequest) =>
    http.put<never, void>(`/api/knowledge/${kbId}`, req),

  /** 库里还有文档时会返回 400，需要先删文档 */
  deleteKb: (kbId: number) => http.delete<never, void>(`/api/knowledge/${kbId}`),

  /* ---------------- 文档 ---------------- */

  /**
   * 上传后后端只投队列（异步解析），接口很快返回；
   * 这里仍把超时放宽到 5 分钟，避免大文件上传本身超时。
   * 注意不要手动设置 Content-Type —— 浏览器要自己带 multipart boundary。
   */
  upload: (kbId: number, file: File, onProgress?: (percent: number) => void) => {
    const fd = new FormData();
    fd.append("file", file);
    return http.post<never, DocumentResponse>(
      `/api/knowledge/${kbId}/documents`,
      fd,
      {
        timeout: 300000,
        onUploadProgress: (e) => {
          if (onProgress && e.total) {
            onProgress(Math.round((e.loaded / e.total) * 100));
          }
        },
      },
    );
  },

  list: (kbId: number, p: { pageNum?: number; pageSize?: number } = {}) =>
    http.get<never, PageResult<DocumentResponse>>(
      `/api/knowledge/${kbId}/documents`,
      { params: p },
    ),

  remove: (kbId: number, docId: number) =>
    http.delete<never, void>(`/api/knowledge/${kbId}/documents/${docId}`),
};
