package com.mg.core.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
//@NoArgsConstructor
//@AllArgsConstructor
@Builder
//@JsonDeserialize(builder = ReserveProductCommand.ReserveProductCommandBuilder.class)
public class ReserveProductCommand {
	
	@TargetAggregateIdentifier
	private final String orderId;
    private final String productId;
    private final String userId;
    private final int quantity;
}
