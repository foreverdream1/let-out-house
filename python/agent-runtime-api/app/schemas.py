from pydantic import BaseModel

class HistoryMessage(BaseModel):
    role:str
    content:str



class ChatRequest(BaseModel):
    conversationId:int
    agentId:int
    query:str
    stream:bool=True
    history:list[HistoryMessage]=[]
    systemPrompt:str|None=None
    modelName:str|None=None
    # 用户私有模型：由 conversation 解密后透传；为空则用全局 .env 配置
    llmBaseUrl:str|None=None
    llmApiKey:str|None=None
    temperature:float|None=None
    maxToken:int|None=None
    topK:int|None=None
    ragEnable:bool|None=None
    kbIds:list[int]=[]