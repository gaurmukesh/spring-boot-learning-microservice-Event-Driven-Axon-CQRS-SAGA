package com.mg.core.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
//@Builder
public class FetchUserPaymentDetailsQuery {
	private String userId;
}
