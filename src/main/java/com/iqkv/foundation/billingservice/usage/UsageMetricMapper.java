package com.iqkv.foundation.billingservice.usage;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UsageMetricMapper {

  List<UsageMetric> findAllActive();

  void upsert(UsageMetric metric);
}
