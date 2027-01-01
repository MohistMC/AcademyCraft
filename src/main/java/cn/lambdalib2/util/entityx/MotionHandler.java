package cn.lambdalib2.util.entityx;

/** 1.12.2 LambdaLib2 MotionHandler：挂在实体/粒子上的按 tick 运动处理器。 */
public abstract class MotionHandler<T> {

    private T target;
    private boolean started;
    private boolean active = true;

    public abstract String getID();

    public abstract void onUpdate();

    public void onStart() {}

    public void onRemove() {}

    public T getTarget() {
        return target;
    }

    public void setTarget(T target) {
        this.target = target;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean hasStarted() {
        return started;
    }

    public void start() {
        if (!started) {
            started = true;
            onStart();
        }
    }

    public void destroy() {
        if (active) {
            active = false;
            onRemove();
        }
    }
}
