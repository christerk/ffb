package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.model.AnimationType;

import java.awt.Dimension;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

public class AnimationProjector {

	private final PitchViewport pitchViewport;

	private final Point2D startWorld;
	private final Point2D endWorld;

	private final double stepping;
	private final double pathLength;
	private final double cutoffDistance;

	private double travelled;

	public AnimationProjector(FieldCoordinate start, FieldCoordinate end, FieldCoordinate interceptor,
			PitchViewport pitchViewport, SteppingStrategy steppingStrategy) {

		this.pitchViewport = pitchViewport;
		stepping = steppingStrategy.findStepping();

		Rectangle2D startSquare = pitchViewport.worldSquare(start);
		Rectangle2D endSquare = pitchViewport.worldSquare(end);

		startWorld = new Point2D.Double(startSquare.getCenterX(), startSquare.getCenterY());

		endWorld = new Point2D.Double(endSquare.getCenterX(), endSquare.getCenterY());

		Dimension startLocal = pitchViewport.toLocal(start, true);
		Dimension endLocal = pitchViewport.toLocal(end, true);
		Dimension cutoffLocal = interceptor != null
				? pitchViewport.toLocal(interceptor, true)
				: endLocal;

		int deltaX = endLocal.width - startLocal.width;
		int deltaY = endLocal.height - startLocal.height;

		if (Math.abs(deltaX) > Math.abs(deltaY)) {
			pathLength = Math.abs(deltaX);
			cutoffDistance = (cutoffLocal.width - startLocal.width) * (deltaX > 0 ? 1 : -1);
		} else {
			pathLength = Math.abs(deltaY);
			cutoffDistance = (cutoffLocal.height - startLocal.height) * (deltaY > 0 ? 1 : -1);
		}
	}

	public Point2D getCurrentWorldPosition() {
		double progress = progress();

		double x = startWorld.getX() + progress * (endWorld.getX() - startWorld.getX());
		double y = startWorld.getY() + progress * (endWorld.getY() - startWorld.getY());

		return new Point2D.Double(x, y);
	}

	public Dimension getCurrentDimension() {
		Point2D local = pitchViewport.worldToLocalTransform().transform(getCurrentWorldPosition(), null);

		return new Dimension(
				(int) Math.floor(local.getX()),
				(int) Math.floor(local.getY()));
	}

	public boolean updateCurrentDimension() {
		travelled += stepping;
		return travelled >= cutoffDistance;
	}

	private double progress() {
		if (pathLength == 0) {
			return 0;
		}

		return travelled / pathLength;
	}

	public double findScale(AnimationType animationType) {
		return findScale(progress() * 2, animationType);
	}

	private double findScale(double pX, AnimationType animationType) {
		if ((AnimationType.PASS == animationType) || (AnimationType.THROW_A_ROCK == animationType)
				|| (AnimationType.THROW_BOMB == animationType)) {
			return 1 - ((pX - 1) * (pX - 1) * 0.5);
		} else if (AnimationType.THROW_TEAM_MATE == animationType || AnimationType.THROW_KEG == animationType) {
			return 1.5 - ((pX - 1) * (pX - 1) * 0.5);
		} else if ((AnimationType.KICK == animationType) || (AnimationType.HAIL_MARY_PASS == animationType)
				|| (AnimationType.HAIL_MARY_BOMB == animationType)) {
			return 1 - ((pX - 1) * (pX - 1) * 0.75);
		} else {
			return 0.0;
		}
	}
}