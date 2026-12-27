package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.ServoImplEx;

@Autonomous(name = "Shooter + Intake Auto", group = "Test")
public class ShooterIntakeAuto extends LinearOpMode {

    // Must match the names in your Robot Controller configuration
    private static final String SHOOTER_NAME = "shooter";  // motor port 0
    private static final String INTAKE_NAME = "intake";    // motor port 1
    private static final String HOOD_NAME = "hood";        // servo port 0

    // Tune these
    private static final double SHOOTER_POWER = 0.8;   // 0 to 1
    private static final double INTAKE_POWER = 0.9;    // 0 to 1
    private static final double RUN_TIME_SEC = 30.0;   // how long the motors run

    // Hood servo
    private static final double HOOD_ANGLE_DEG = 90.0;     // how far to rotate from the start position
    // With the full pulse range set above, the servo covers its full 300 degrees
    private static final double SERVO_RANGE_DEG = 300.0;
    // First position (0 to 1). 0.257 is the same physical spot as the previous version's first position.
    private static final double HOOD_START_POS = 0.257;
    private static final double HOOD_FIRST_EXTRA_DEG = 0.0; // add degrees here to move the first position further
    private static final double HOOD_SWITCH_TIME_SEC = 5.0; // hood stays in first position this long, then moves

    @Override
    public void runOpMode() {
        DcMotor shooter = hardwareMap.get(DcMotor.class, SHOOTER_NAME);
        DcMotor intake = hardwareMap.get(DcMotor.class, INTAKE_NAME);
        ServoImplEx hood = hardwareMap.get(ServoImplEx.class, HOOD_NAME);
        // Use the goBILDA servo's full pulse range (500 to 2500 microseconds).
        // This gives the full 300 degrees, about 15 degrees more travel at the low end.
        hood.setPwmRange(new PwmControl.PwmRange(500, 2500));

        // Flip either one to REVERSE if it spins the wrong way
        shooter.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.REVERSE);

        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        intake.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        // Servo position is a number from 0 to 1 that covers the servo's whole range
        // First position: the base position plus a few extra degrees
        double hoodStart = HOOD_START_POS + (HOOD_FIRST_EXTRA_DEG / SERVO_RANGE_DEG);
        // Second position: 90 degrees the opposite way ("up"), so the position number goes DOWN.
        // If the hood goes the wrong way, change the minus to a plus.
        double hoodRotated = hoodStart - (HOOD_ANGLE_DEG / SERVO_RANGE_DEG);
        // The servo can't go below 0 or above 1, so the move may be shorter than 90 degrees
        hoodStart = Math.max(0.0, Math.min(1.0, hoodStart));
        hoodRotated = Math.max(0.0, Math.min(1.0, hoodRotated));

        // The hood is NOT moved during Init. It only moves after Start.

        telemetry.addLine("Ready. Press Start to run flywheel + intake + hood.");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            shooter.setPower(SHOOTER_POWER);
            intake.setPower(INTAKE_POWER);
            hood.setPosition(hoodStart);   // first position
            resetRuntime();

            boolean hoodMoved = false;

            while (opModeIsActive() && getRuntime() < RUN_TIME_SEC) {
                // After 8 seconds in the first position, move to the second position and stay there
                if (!hoodMoved && getRuntime() >= HOOD_SWITCH_TIME_SEC) {
                    hood.setPosition(hoodRotated);
                    hoodMoved = true;
                }

                telemetry.addData("Shooter power", SHOOTER_POWER);
                telemetry.addData("Intake power", INTAKE_POWER);
                telemetry.addData("Hood", hoodMoved ? "second position" : "first position");
                telemetry.addData("Time", "%.1f / %.1f s", getRuntime(), RUN_TIME_SEC);
                telemetry.update();
            }

            // Motors stop at the end. The hood stays in the second position.
            shooter.setPower(0);
            intake.setPower(0);
        }
    }
}
