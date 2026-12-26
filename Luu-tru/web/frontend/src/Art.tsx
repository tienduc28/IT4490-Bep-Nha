export function Harvest() {
  return (
    <svg viewBox="0 0 600 478" className="harvest" aria-hidden="true">
      <defs>
        <g id="leaf">
          <path fill="#477644" d="M0 0 Q-83 -96 -1 -170 Q89 -92 0 0" />
          <path
            d="M0 0Q9 -70 0 -141M3 -58L-23 -94M4 -89L22 -115"
            stroke="#b3cd79"
            fill="none"
            strokeWidth="4"
          />
        </g>
        <g id="tom">
          <path fill="#e64c29" d="M0 4C-70 -24 -88 93 0 103C86 99 75 -19 0 4" />
          <path
            d="M-44 56Q-45 34 -29 29"
            fill="none"
            stroke="#ff9b68"
            strokeLinecap="round"
            strokeWidth="8"
          />
          <path
            fill="#25513c"
            d="M0 5L-38 -3L-13 13L-34 24L-3 19L17 39L15 16L43 15L9 6L20 -17Z"
          />
        </g>
        <g id="star" fill="#f3bb46">
          <path d="M0 -22Q2 0 18 0Q0 4 0 22Q-2 2 -18 0Q-3 0 0 -22" />
        </g>
      </defs>
      <ellipse
        cx="309"
        cy="434"
        rx="235"
        ry="21"
        fill="#11392d"
        opacity=".22"
      />
      <use href="#star" x="75" y="122" />
      <use href="#star" x="537" y="198" />
      <g transform="translate(209 295)">
        <use href="#leaf" transform="rotate(-54) scale(1.15)" />
        <use href="#leaf" transform="rotate(-24) scale(1.36)" />
        <use href="#leaf" transform="rotate(10) scale(1.28)" />
      </g>
      <g transform="translate(320 253) rotate(25)">
        <rect x="-46" y="-208" width="92" height="296" rx="46" fill="#f7af4e" />
        <path
          d="M-44 -130L16 -173M-44 -64L16 -107M-44 2L16 -41"
          stroke="#cd6a2f"
          strokeLinecap="round"
          strokeWidth="13"
        />
      </g>
      <g transform="translate(400 262)">
        <use href="#leaf" transform="rotate(54) scale(.95)" />
        <use href="#leaf" transform="rotate(20) scale(.82)" />
      </g>
      <path d="M320 292Q271 196 388 154Q432 258 320 292" fill="#c3cd6c" />
      <use href="#tom" transform="translate(246 182) rotate(-14) scale(1.15)" />
      <ellipse
        cx="330"
        cy="253"
        rx="43"
        ry="60"
        fill="#fff1ce"
        transform="rotate(25 330 253)"
      />
      <ellipse cx="186" cy="257" rx="43" ry="52" fill="#ffd570" />
      <path d="M110 261L156 427Q311 456 466 427L505 261" fill="#dba469" />
      <path
        d="M129 299H485L480 316H135ZM144 354H472L467 371H147Z"
        fill="#aa6741"
      />
      <rect x="99" y="252" width="418" height="37" rx="10" fill="#f5cc8b" />
      <path
        d="M139 289L178 430M475 289L441 430"
        stroke="#f8c67f"
        strokeWidth="29"
      />
      <rect
        x="237"
        y="303"
        rx="12"
        width="145"
        height="106"
        fill="#fff7da"
        transform="rotate(-6 310 355)"
      />
      <path
        fill="#357450"
        d="M307 364Q265 362 266 331Q306 328 307 364M308 367Q313 318 355 318Q353 359 308 367"
      />
      <path stroke="#357450" d="M308 356V384" strokeWidth="7" />
      <use href="#tom" transform="translate(115 347) rotate(14) scale(.94)" />
      <g transform="translate(469 395) rotate(18)">
        <ellipse rx="78" ry="40" fill="#699043" />
        <ellipse rx="68" ry="33" fill="#d4e58e" />
        <ellipse cx="19" cy="0" rx="29" ry="26" fill="#935232" />
        <ellipse cx="26" cy="-6" rx="12" ry="9" fill="#b97749" />
      </g>
      <use href="#star" x="253" y="51" />
    </svg>
  );
}
