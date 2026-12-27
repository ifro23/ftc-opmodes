package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.Servo;

@Autonomous(name = "Servo Test Auto", group = "Test")
public class ServoTestAuto extends LinearOpMode {

    // Must match the name in your Robot Controller configuration (servo port 0)
    private static final String HOOD_NAME = "hood";

    // Positions to visit, 0 to 1. Keep these inside the range your hood can
    // safely move so it doesn't hit anything. With a 300 degree servo,
    // 0.27 is about 81 degrees.
    private static final double[] POSITIONS = {0.0, 0.1, 0.2, 0.27};

    // How long to hold each position (seconds)
    private static final double HOLD_TIME_SEC = 1.5;

    @Override
    public void runOpMode() {
        Servo hood = hardwareMap.get(Servo.class, HOOD_NAME);

        telemetry.addLine("Ready. Press Start. Only the servo moves.");
        telemetry.addLine("Press STOP to end.");
        telemetry.update();

        waitForStart();

        int index = 0;
        int direction = 1; // 1 = moving up the list, -1 = moving back down

        // Keeps going until you press STOP
        while (opModeIsActive()) {
            double target = POSITIONS[index];
            hood.setPosition(target);

            telemetry.addData("Servo position", "%.2f", target);
            telemetry.addData("Step", "%d of %d", index + 1, POSITIONS.length);
            telemetry.update();

            sleep((long) (HOLD_TIME_SEC * 1000));

            // Bounce back and forth through the list
            if (index + direction >= POSITIONS.length || index + direction < 0) {
                direction = -direction;
            }
            index += direction;
        }
    }
}
