package com.tom.createterminal.behaviour;

import java.util.function.Function;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;

import com.tom.createterminal.menu.ITerminal;

public class TerminalBehaviour extends MovementBehaviour {
	private final Function<ContraptionWorld, ITerminal> instanceFactory;

	public TerminalBehaviour(Function<ContraptionWorld, ITerminal> instanceFactory) {
		this.instanceFactory = instanceFactory;
	}

	@Override
	public void tick(MovementContext context) {
		if (context.world.isClientSide())return;
		getInstanceFrom(context).updateServer();
	}

	public ITerminal getInstanceFrom(MovementContext ctx) {
		if (!(ctx.temporaryData instanceof ITerminal))
			ctx.temporaryData = instanceFactory.apply(new ContraptionWorld(this, ctx));
		return (ITerminal) ctx.temporaryData;
	}
}
