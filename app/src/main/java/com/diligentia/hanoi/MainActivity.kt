package com.diligentia.hanoi

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), HanoiView.Listener {

    private lateinit var hanoiView: HanoiView
    private lateinit var movesText: TextView
    private lateinit var optimalText: TextView
    private lateinit var disksText: TextView

    private var diskCount = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hanoiView = findViewById(R.id.hanoiView)
        movesText = findViewById(R.id.movesText)
        optimalText = findViewById(R.id.optimalText)
        disksText = findViewById(R.id.disksText)

        hanoiView.listener = this

        findViewById<Button>(R.id.addDiskButton).setOnClickListener {
            if (diskCount < 8) {
                diskCount++
                restart()
            }
        }
        findViewById<Button>(R.id.removeDiskButton).setOnClickListener {
            if (diskCount > 3) {
                diskCount--
                restart()
            }
        }
        findViewById<Button>(R.id.resetButton).setOnClickListener { restart() }

        restart()
    }

    private fun restart() {
        hanoiView.setup(diskCount)
        disksText.text = getString(R.string.disks_label, diskCount)
        optimalText.text = getString(R.string.optimal, hanoiView.optimalMoves())
    }

    override fun onMove(moveCount: Int) {
        movesText.text = getString(R.string.moves, moveCount)
    }

    override fun onInvalidMove() {
        Toast.makeText(this, R.string.invalid_move, Toast.LENGTH_SHORT).show()
    }

    override fun onWin(moveCount: Int, optimalMoves: Int) {
        AlertDialog.Builder(this)
            .setTitle(R.string.app_name)
            .setMessage(getString(R.string.win, moveCount, optimalMoves))
            .setPositiveButton(R.string.reset) { _, _ -> restart() }
            .setCancelable(true)
            .show()
    }
}
