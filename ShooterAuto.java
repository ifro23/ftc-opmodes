package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

@Autonomous(name = "Shooter Test Auto", group = "Test")
public class ShooterAuto extends LinearOpMode {

    // Must match the name in your Robot Controller configuration (motor port 0)
    private static final String SHOOTER_NAME = "shooter";

    // Tune these
    private static final double SHOOTER_POWER = 0.8;   // 0 to 1
    private static final double RUN_TIME_SEC = 5.0;    // how long to run

    @Override
    public void runOpMode() {
        DcMotor shooter = hardwareMap.get(DcMotor.class, SHOOTER_NAME);

        // Flip to REVERSE if it spins the wrong way
        shooter.setDirection(DcMotorSimple.Direction.FORWARD);

        // Shooters should spin freely when stopped
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        telemetry.addLine("Ready. Press Start to run the shooter.");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            shooter.setPower(SHOOTER_POWER);
            resetRuntime();

            while (opModeIsActive() && getRuntime() < RUN_TIME_SEC) {
                telemetry.addData("Shooter power", SHOOTER_POWER);
                telemetry.addData("Time", "%.1f / %.1f s", getRuntime(), RUN_TIME_SEC);
                telemetry.update();
            }

            shooter.setPower(0);
        }
    }
}
