package com.lethouse.billing.service.impl;

import com.lethouse.billing.dto.UsageReportRequest;
import com.lethouse.billing.entity.ModelPrice;
import com.lethouse.billing.entity.TokenUsageLog;
import com.lethouse.billing.mapper.ModelPriceMapper;
import com.lethouse.billing.mapper.TokenUsageLogMapper;
import com.lethouse.billing.mapper.UserModelPriceMapper;
import com.lethouse.common.quota.TenantQuotaMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("计费核心逻辑")
@ExtendWith(MockitoExtension.class)
class BillingServiceImplTest {

    @Mock
    ModelPriceMapper modelPriceMapper;
    @Mock
    TokenUsageLogMapper tokenUsageLogMapper;
    @Mock
    TenantQuotaMapper tenantQuotaMapper;
    @Mock
    UserModelPriceMapper userModelPriceMapper;
    @InjectMocks
    BillingServiceImpl service;

    @Test
    void 已存在同一messageId时跳过插入() {
        when(tokenUsageLogMapper.selectCount(any())).thenReturn(1L);

        service.report(request("qwen-plus", 1000, 500), 1L);

        verify(tokenUsageLogMapper, never()).insert(any(TokenUsageLog.class));
    }

    @Test
    void 按单价正确计价() {
        when(tokenUsageLogMapper.selectCount(any())).thenReturn(0L);
        when(modelPriceMapper.selectOne(any())).thenReturn(price("0.8", "2.0"));

        service.report(request("qwen-plus", 1000, 500), 1L);

        TokenUsageLog saved  =  captureInserted();
        // 1000/1e6*0.8 = 0.0008 ; 500/1e6*2.0 = 0.001 ; 合计 0.0018
        assertThat(saved.getInputCost()).isEqualByComparingTo(new BigDecimal("0.000800"));
        assertThat(saved.getOutputCost()).isEqualByComparingTo(new BigDecimal("0.001000"));
        assertThat(saved.getTotalCost()).isEqualByComparingTo(new BigDecimal("0.001800"));
        assertThat(saved.getTenantId()).isEqualTo(1L);
        assertThat(saved.getModelName()).isEqualTo("qwen-plus");
    }

    @Test
    void 未配价模型记0元但仍然落库() {
        when(tokenUsageLogMapper.selectCount(any())).thenReturn(0L);
        when(modelPriceMapper.selectOne(any())).thenReturn(null);

        service.report(request("unknown-model", 5000, 5000), 1L);

        TokenUsageLog saved  =  captureInserted();
        assertThat(saved.getTotalCost()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(saved.getModelName()).isEqualTo("unknown-model");
        assertThat(saved.getInputTokens()).isEqualTo(5000);
    }

    @Test
    void 并发重复上报时唯一键冲突被吞掉() {
        when(tokenUsageLogMapper.selectCount(any())).thenReturn(0L);
        when(modelPriceMapper.selectOne(any())).thenReturn(price("0.8", "2.0"));
        when(tokenUsageLogMapper.insert(any(TokenUsageLog.class)))
                .thenThrow(new DuplicateKeyException("uk_tenant_message"));

        assertThatCode(() -> service.report(request("qwen-plus", 10, 10), 1L))
                .doesNotThrowAnyException();
    }

    // ---------- helpers ----------

    private TokenUsageLog captureInserted() {
        ArgumentCaptor<TokenUsageLog> captor  =  ArgumentCaptor.forClass(TokenUsageLog.class);
        verify(tokenUsageLogMapper).insert(captor.capture());
        return captor.getValue();
    }

    private static UsageReportRequest request(String model, int in, int out) {
        UsageReportRequest r  =  new UsageReportRequest();
        r.setMessageId(900001L);
        r.setConversationId(1L);
        r.setAgentId(1L);
        r.setUserId(1L);
        r.setModelName(model);
        r.setInputTokens(in);
        r.setOutputTokens(out);
        return r;
    }

    private static ModelPrice price(String in, String out) {
        ModelPrice p  =  new ModelPrice();
        p.setInputPrice(new BigDecimal(in));
        p.setOutputPrice(new BigDecimal(out));
        p.setStatus(1);
        return p;
    }
}
