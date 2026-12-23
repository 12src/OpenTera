package opentera.event.input;

import net.minecraft.util.MovementInput;

public class MovementInputUpdateEvent {
    private final MovementInput movementInput;

    public MovementInputUpdateEvent(MovementInput movementInput) {
        this.movementInput = movementInput;
    }

    public MovementInput getMovementInput() {
        return movementInput;
    }

    public boolean canEqual(Object other) {
        return other instanceof MovementInputUpdateEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MovementInputUpdateEvent)) return false;
        MovementInputUpdateEvent that = (MovementInputUpdateEvent) other;
        if (!that.canEqual(this)) return false;
        MovementInput input = getMovementInput();
        MovementInput otherInput = that.getMovementInput();
        return input == null ? otherInput == null : input.equals(otherInput);
    }

    @Override
    public int hashCode() {
        int result = 1;
        MovementInput movementInput = getMovementInput();
        result = result * 59 + (movementInput == null ? 43 : movementInput.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "MovementInputUpdateEvent(movementInput=" + getMovementInput() + ")";
    }
}
